package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.location.GeocodingFailureReason;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.util.Coordinates;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Point;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;

class What3WordsClientTest {

  private static final SecretValue KEY = new SecretValue("made-up-key");
  private static final String TO_COORDINATES =
      "https://w3w.test/v3/convert-to-coordinates?words=filled.count.soap";
  private static final Point POINT = Coordinates.toPoint(51.520847, -0.195521);
  private static final String REPLY =
      """
      {"country": "GB", "nearestPlace": "Bayswater, London",
       "coordinates": {"lng": -0.195521, "lat": 51.520847},
       "words": "filled.count.soap", "language": "en"}
      """;

  private final RestClient.Builder builder = RestClient.builder().baseUrl("https://w3w.test/v3");
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final What3WordsClient client = new What3WordsClient(builder.build());

  @Test
  void AC7_findsTheCoordinatesOfAnAddress() {
    expect(TO_COORDINATES).andRespond(withSuccess(REPLY, MediaType.APPLICATION_JSON));

    assertThat(client.findCoordinates(KEY, "filled.count.soap"))
        .isEqualTo(new LocationDto(POINT, null, null, null, null, null, "filled.count.soap", null));
  }

  @Test
  void AC7_findsTheAddressOfAPoint() {
    expect("https://w3w.test/v3/convert-to-3wa?coordinates=51.5208470,-0.1955210&language=en")
        .andRespond(withSuccess(REPLY, MediaType.APPLICATION_JSON));

    assertThat(client.findWords(KEY, POINT)).isEqualTo("filled.count.soap");
  }

  @ParameterizedTest
  @CsvSource({
    "400, BadWords, NOT_FOUND",
    "400, BadFormat, SERVICE_UNAVAILABLE",
    "401, InvalidKey, SERVICE_UNAVAILABLE",
    "402, QuotaExceeded, SERVICE_UNAVAILABLE",
    "500, InternalServerError, SERVICE_UNAVAILABLE",
  })
  void AC10_anErrorKeepsOnlyItsKindAndHttpStatus(
      int status, String code, GeocodingFailureReason reason) {
    expect(TO_COORDINATES)
        .andRespond(
            withStatus(HttpStatus.valueOf(status))
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                    "{\"error\": {\"code\": \"%s\", \"message\": \"filled.count.soap\"}}"
                        .formatted(code)));

    assertFailure(client, KEY, reason, "HTTP " + status);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "{}", "filled.count.soap", "{\"words\": \"filled.count.soap\"}"})
  void AC10_anUnreadableAnswerMeansThatTheServiceIsUnavailable(String reply) {
    expect(TO_COORDINATES).andRespond(withSuccess(reply, MediaType.APPLICATION_JSON));

    assertFailure(client, KEY, GeocodingFailureReason.SERVICE_UNAVAILABLE, "no usable answer");
  }

  @Test
  void AC10_asksAgainOnceIfItWasTooFast() {
    expect(TO_COORDINATES).andRespond(withTooManyRequests());
    expect(TO_COORDINATES).andRespond(withSuccess(REPLY, MediaType.APPLICATION_JSON));

    assertThat(client.findCoordinates(KEY, "filled.count.soap").latLong()).isEqualTo(POINT);
    server.verify();
  }

  @Test
  void AC12_aKeyThatCannotBeSentIsNeverQuoted() {
    What3WordsClient realClient =
        new What3WordsClient(
            RestClient.builder()
                .baseUrl("http://localhost:1")
                .requestFactory(new JdkClientHttpRequestFactory())
                .build());

    assertFailure(
        realClient,
        new SecretValue("bad\nkey"),
        GeocodingFailureReason.SERVICE_UNAVAILABLE,
        "no usable answer");
  }

  private ResponseActions expect(String uri) {
    return server.expect(requestTo(uri)).andExpect(header("X-Api-Key", KEY.value()));
  }

  private static void assertFailure(
      What3WordsClient client, SecretValue key, GeocodingFailureReason reason, String answer) {
    LookupFailedException failure =
        catchThrowableOfType(
            LookupFailedException.class, () -> client.findCoordinates(key, "filled.count.soap"));
    assertThat(failure.getReason()).isEqualTo(reason);
    assertThat(failure).hasNoCause().hasMessage(reason + " (" + answer + ")");
  }
}
