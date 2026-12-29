package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.location.GeocodingFailureReason;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.util.Coordinates;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Point;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TomTomClientTest {

  private static final SecretValue KEY = new SecretValue("made-up-key");
  private static final String SEARCH = "https://tomtom.test/search/2/geocode/";
  private static final String SEARCH_SETTINGS =
      ".json?countrySet=US,PR,GU,VI,AS,MP&limit=5&key=made-up-key";
  private static final String REVERSE = "https://tomtom.test/search/2/reverseGeocode/";
  private static final Point POINT = Coordinates.toPoint(38.9142, -94.3781);

  private final RestClient.Builder builder = RestClient.builder().baseUrl("https://tomtom.test");
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final TomTomClient client = new TomTomClient(builder.build());

  @Test
  void AC7_findsAnAddressInTheUsAndItsTerritories() {
    respond(
        SEARCH + "220%20SE%20Green%20St,%20Lee's%20Summit".replace(",", "%2C").replace("'", "%27"),
        searchReply("Point Address", "1"));

    LocationDto location = client.findAddress(KEY, "220 SE Green St, Lee's Summit");

    assertThat(location)
        .isEqualTo(
            new LocationDto(
                POINT, "220 SE Green St", "Lee's Summit", "Jackson", "MO", null, null, null));
    server.verify();
  }

  @Test
  void AC7_findsCrossStreets() {
    respond(
        SEARCH + "Douglas%20%26%20Tudor%2C%20Lee%27s%20Summit",
        """
        {"results": [
          {"type": "Street", "matchConfidence": {"score": 0.9},
           "address": {"streetName": "Douglas St"}, "position": {"lat": 1, "lon": 2}},
          {"type": "Cross Street", "matchConfidence": {"score": 0.9},
           "address": {"streetName": "Douglas St & Tudor Rd", "municipality": "Lee's Summit",
             "countrySecondarySubdivision": "Jackson", "countrySubdivision": "MO"},
           "position": {"lat": 38.9142, "lon": -94.3781}}]}
        """);

    assertThat(client.findCrossStreets(KEY, "Douglas & Tudor, Lee's Summit"))
        .isEqualTo(
            new LocationDto(
                POINT, null, "Lee's Summit", "Jackson", "MO", "Douglas St & Tudor Rd", null, null));
  }

  @Test
  void AC7_findsTheNearestAddress() {
    respond(
        REVERSE + "38.9142000,-94.3781000.json?key=made-up-key",
        """
        {"addresses": [{"address": {"streetNumber": "220", "streetName": "SE Green St",
           "municipality": "Lee's Summit", "countrySecondarySubdivision": "Jackson",
           "countrySubdivision": "Missouri", "countrySubdivisionCode": "MO"},
          "position": "38.914300,-94.378200"}]}
        """);

    assertThat(client.findNearestAddress(KEY, POINT))
        .isEqualTo(
            new LocationDto(
                null, "220 SE Green St", "Lee's Summit", "Jackson", "MO", null, null, null));
  }

  @Test
  void AC7_findsTheNearestCrossStreet() {
    respond(
        REVERSE + "crossStreet/38.9142000,-94.3781000.json?limit=1&key=made-up-key",
        """
        {"addresses": [{"address": {"streetName": "Douglas St & Tudor Rd",
           "crossStreet": "Douglas St"}, "position": "38.914300,-94.378200"}]}
        """);

    assertThat(client.findNearestCrossStreet(KEY, POINT)).isEqualTo("Douglas St & Tudor Rd");
  }

  @ParameterizedTest
  @CsvSource({
    "Point Address, 0.79",
    "Point Address, 0",
    "Street, 0.5",
    "Geography, 1",
    "Unknown, 1",
  })
  void AC11_aWeakMatchOrOnlyAnAreaCountsAsNotFound(String type, String score) {
    respond(SEARCH + "address", searchReply(type, score));

    assertNotFound(() -> client.findAddress(KEY, "address"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"Point Address", "Address Range", "Street", "Cross Street"})
  void AC11_aGoodMatchAtStreetLevelIsFound(String type) {
    respond(SEARCH + "address", searchReply(type, "0.8"));

    assertThat(client.findAddress(KEY, "address").latLong()).isEqualTo(POINT);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"results\": []}",
        "{}",
        "{\"results\": [{\"type\": \"Point Address\", \"address\": {}}]}",
        "{\"results\": [{\"matchConfidence\": {\"score\": 1}}]}",
        "{\"results\": [{\"type\": \"Street\", \"matchConfidence\": {\"score\": 1}}]}",
      })
  void AC11_noMatchOrOneWithoutAScoreIsNotFound(String reply) {
    respond(SEARCH + "address", reply);

    assertNotFound(() -> client.findAddress(KEY, "address"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"{\"addresses\": []}", "{\"addresses\": [{\"address\": {\"streetName\": \"\"}}]}"})
  void AC10_aPointWithoutStreetsNearbyIsNotFound(String reply) {
    respond(REVERSE + "38.9142000,-94.3781000.json?key=made-up-key", reply);

    assertNotFound(() -> client.findNearestAddress(KEY, POINT));
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 500, 503})
  void AC12_anErrorKeepsOnlyItsHttpStatus(int status) {
    server
        .expect(requestTo(SEARCH + "address" + SEARCH_SETTINGS))
        .andRespond(withStatus(HttpStatus.valueOf(status)).body("made-up-key address"));

    assertUnavailable(client, "HTTP " + status);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "null", "<html>made-up-key</html>", "{\"results\": 1}"})
  void AC12_anUnreadableAnswerIsNeverQuoted(String reply) {
    respond(SEARCH + "address", reply);

    assertUnavailable(client, "no usable answer");
  }

  @Test
  void AC12_anUnreachableServiceNeverQuotesTheWebAddress() {
    RestClient unreachable = RestClient.builder().baseUrl("http://localhost:1").build();

    assertUnavailable(new TomTomClient(unreachable), "no usable answer");
  }

  @Test
  void AC10_asksAgainOnceIfItWasTooFast() {
    server
        .expect(requestTo(SEARCH + "address" + SEARCH_SETTINGS))
        .andRespond(withTooManyRequests());
    respond(SEARCH + "address", searchReply("Street", "1"));

    assertThat(client.findAddress(KEY, "address").city()).isEqualTo("Lee's Summit");
    server.verify();
  }

  @Test
  void AC10_doesNotAskAThirdTime() {
    server
        .expect(requestTo(SEARCH + "address" + SEARCH_SETTINGS))
        .andRespond(withTooManyRequests());
    server
        .expect(requestTo(SEARCH + "address" + SEARCH_SETTINGS))
        .andRespond(withTooManyRequests());

    assertUnavailable(client, "HTTP 429");
    server.verify();
  }

  @Test
  void AC12_oddCharactersCannotChangeTheRequest() {
    respond(SEARCH + "a%2F..%2Fb%3Fkey%3Dother%26x%23%7Bkey%7D%25", searchReply("Street", "1"));

    client.findAddress(KEY, "a/../b?key=other&x#{key}%");

    server.verify();
  }

  private void respond(String uri, String json) {
    String settings = uri.startsWith(SEARCH) ? SEARCH_SETTINGS : "";
    server
        .expect(requestTo(uri + settings))
        .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
  }

  private static String searchReply(String type, String score) {
    return """
    {"results": [{"type": "%s", "matchConfidence": {"score": %s},
      "address": {"streetNumber": "220", "streetName": "SE Green St",
        "municipality": "Lee's Summit", "countrySecondarySubdivision": "Jackson",
        "countrySubdivision": "MO", "postalCode": "64063"},
      "position": {"lat": 38.9142, "lon": -94.3781}}]}
    """
        .formatted(type, score);
  }

  private static void assertNotFound(ThrowingCallable lookup) {
    LookupFailedException failure = catchThrowableOfType(LookupFailedException.class, lookup);
    assertThat(failure.getReason()).isEqualTo(GeocodingFailureReason.NOT_FOUND);
    assertThat(failure.getAnswer()).isEqualTo("HTTP 200");
  }

  private static void assertUnavailable(TomTomClient client, String answer) {
    LookupFailedException failure =
        catchThrowableOfType(LookupFailedException.class, () -> client.findAddress(KEY, "address"));
    assertThat(failure.getReason()).isEqualTo(GeocodingFailureReason.SERVICE_UNAVAILABLE);
    assertThat(failure).hasNoCause().hasMessage("SERVICE_UNAVAILABLE (" + answer + ")");
  }
}
