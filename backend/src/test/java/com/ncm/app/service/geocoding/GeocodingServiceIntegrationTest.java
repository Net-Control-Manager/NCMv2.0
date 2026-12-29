package com.ncm.app.service.geocoding;

import static com.ncm.app.dto.location.GeocodingFailureReason.KEY_MISSING;
import static com.ncm.app.dto.location.GeocodingFailureReason.NOT_FOUND;
import static com.ncm.app.dto.location.GeocodingFailureReason.SERVICE_UNAVAILABLE;
import static com.ncm.app.dto.location.LocationForm.COORDINATES;
import static com.ncm.app.dto.location.LocationForm.CROSS_STREET;
import static com.ncm.app.dto.location.LocationForm.GRID_SQUARE;
import static com.ncm.app.dto.location.LocationForm.STREET_ADDRESS;
import static com.ncm.app.dto.location.LocationForm.WHAT3WORDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.app.dto.location.CrossStreets;
import com.ncm.app.dto.location.GeocodingFailure;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.util.Coordinates;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Point;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionOperations;

@ExtendWith(OutputCaptureExtension.class)
class GeocodingServiceIntegrationTest extends IntegrationTest {

  private static final Point POINT = Coordinates.toPoint(38.9142, -94.3781);
  private static final CrossStreets CROSS_STREETS =
      new CrossStreets(List.of("Douglas", "Tudor"), "Lee's Summit");
  private static final LocationDto LOCATION =
      new LocationDto(
          POINT,
          "220 SE Green St",
          "Lee's Summit",
          "Jackson",
          "MO",
          "Douglas St & Tudor Rd",
          "filled.count.soap",
          "EM28TV");

  private final GeocodingService service;
  private final TestGeocoding testGeocoding;
  private final TransactionOperations transaction;

  @Autowired
  GeocodingServiceIntegrationTest(
      GeocodingService service, TestGeocoding testGeocoding, TransactionOperations transaction) {
    this.service = service;
    this.testGeocoding = testGeocoding;
    this.transaction = transaction;
  }

  @BeforeEach
  void everythingWorks() throws Exception {
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
  }

  @AfterEach
  void reset() {
    testGeocoding.reset();
  }

  @Test
  void AC7_anAddressGivesEveryForm() {
    assertComplete(service.convertAddress("220 SE Green St, 64063"), "220 SE Green St, 64063");
    // The address is known already, so its nearest one isn't looked up.
    assertThat(GeocodingStandIn.requestedPaths()).hasSize(3);
  }

  @Test
  void AC7_crossStreetsGiveEveryForm() {
    assertComplete(service.convertCrossStreets("{json}", CROSS_STREETS), "{json}");
    assertThat(GeocodingStandIn.requestedPaths())
        .hasSize(3)
        .contains("/search/2/geocode/Douglas & Tudor, Lee's Summit.json");
  }

  @Test
  void AC7_coordinatesGiveEveryForm() {
    assertComplete(service.convertCoordinates("38.9142 -94.3781", POINT), "38.9142 -94.3781");
  }

  @Test
  void AC7_aWhat3wordsAddressGivesEveryForm() {
    assertComplete(service.convertWhat3Words("///filled.count.soap"), "///filled.count.soap");
  }

  @Test
  void AC7_aGridSquareGivesEveryFormForItsCentre() {
    GeocodingResult result = service.convertGridSquare("em28");

    assertThat(result.failures()).isEmpty();
    assertThat(result.location().latLong()).isEqualTo(Coordinates.toPoint(38.5, -95));
    assertThat(result.location().gridSquare()).isEqualTo("EM28");
    assertThat(result.location().what3words()).isEqualTo(LOCATION.what3words());
    assertThat(result.location().state()).isEqualTo("MO");
  }

  @Test
  void AC10_withoutKeysTheGridSquareStillWorks() {
    testGeocoding.removeKeys();

    GeocodingResult result = service.convertCoordinates("typed", POINT);

    assertThat(result.input()).isEqualTo("typed");
    assertThat(result.location())
        .isEqualTo(new LocationDto(POINT, null, null, null, null, null, null, "EM28TV"));
    assertThat(result.failures())
        .containsExactly(
            new GeocodingFailure(STREET_ADDRESS, KEY_MISSING),
            new GeocodingFailure(CROSS_STREET, KEY_MISSING),
            new GeocodingFailure(WHAT3WORDS, KEY_MISSING));
  }

  @Test
  void AC10_AC12_keysThatCannotBeDecryptedAreAFailureAndLogged(CapturedOutput log) {
    testGeocoding.makeKeysUnreadable();

    GeocodingResult result = service.convertCoordinates("typed", POINT);

    assertThat(result.location().gridSquare()).isEqualTo("EM28TV");
    assertThat(result.failures())
        .containsExactly(
            new GeocodingFailure(STREET_ADDRESS, SERVICE_UNAVAILABLE),
            new GeocodingFailure(CROSS_STREET, SERVICE_UNAVAILABLE),
            new GeocodingFailure(WHAT3WORDS, SERVICE_UNAVAILABLE));
    assertThat(GeocodingStandIn.requestedPaths()).isEmpty();
    assertThat(log)
        .contains("TOMTOM_API_KEY can't be read: ", "AEADBadTagException")
        .doesNotContain(TestGeocoding.KEY, "38.9142");
  }

  @Test
  void AC10_oneFailingServiceDoesNotStopTheOther() {
    GeocodingStandIn.reply(TestGeocoding.TO_WORDS, 500, "{}");

    GeocodingResult result = service.convertCoordinates("typed", POINT);

    assertThat(result.location().streetAddress()).isEqualTo("220 SE Green St");
    assertThat(result.location().what3words()).isNull();
    assertThat(result.failures())
        .containsExactly(new GeocodingFailure(WHAT3WORDS, SERVICE_UNAVAILABLE));
  }

  @Test
  void AC10_withoutCoordinatesNothingElseIsLookedUp() {
    GeocodingStandIn.reply(TestGeocoding.SEARCH, 200, "{\"results\": []}");

    assertFailed(
        service.convertAddress("nowhere"),
        "nowhere",
        new GeocodingFailure(STREET_ADDRESS, NOT_FOUND));
    assertThat(GeocodingStandIn.requestedPaths()).hasSize(1);
  }

  @Test
  void AC10_whatCannotBeALocationIsRefusedWithoutAskingAService() {
    Point outOfRange = Coordinates.toPoint(91, 0);

    assertFailed(
        service.convertCoordinates("91 0", outOfRange),
        "91 0",
        new GeocodingFailure(COORDINATES, NOT_FOUND));
    assertFailed(
        service.convertGridSquare("ZZ99"), "ZZ99", new GeocodingFailure(GRID_SQUARE, NOT_FOUND));
    assertFailed(
        service.convertWhat3Words("one.two"),
        "one.two",
        new GeocodingFailure(WHAT3WORDS, NOT_FOUND));
    for (CrossStreets incomplete :
        List.of(
            new CrossStreets(null, "City"),
            new CrossStreets(List.of("Douglas"), "City"),
            new CrossStreets(List.of("Douglas", " "), "City"),
            new CrossStreets(List.of("A", "B", "C"), "City"),
            new CrossStreets(List.of("Douglas", "Tudor"), null))) {
      assertFailed(
          service.convertCrossStreets("{json}", incomplete),
          "{json}",
          new GeocodingFailure(CROSS_STREET, NOT_FOUND));
    }
    assertThat(GeocodingStandIn.requestedPaths()).isEmpty();
  }

  @Test
  void refusesToRunInATransaction() {
    assertThatExceptionOfType(IllegalTransactionStateException.class)
        .isThrownBy(() -> transaction.execute(status -> service.convertAddress("address")));
    assertThat(GeocodingStandIn.requestedPaths()).isEmpty();
  }

  @Test
  void AC12_aResultNeverShowsItsLocationAsText() {
    assertThat(service.convertCoordinates("38.9142 -94.3781", POINT).toString())
        .doesNotContain("38.9142", "Green");
    assertThat(CROSS_STREETS.toString()).doesNotContain("Douglas", "Summit");
  }

  private static void assertComplete(GeocodingResult result, String input) {
    assertThat(result.input()).isEqualTo(input);
    assertThat(result.failures()).isEmpty();
    assertThat(result.location()).isEqualTo(LOCATION);
  }

  private static void assertFailed(GeocodingResult result, String input, GeocodingFailure failure) {
    assertThat(result.input()).isEqualTo(input);
    assertThat(result.hasCoordinates()).isFalse();
    assertThat(result.location()).isEqualTo(LocationDto.UNKNOWN);
    assertThat(result.failures()).containsExactly(failure);
  }
}
