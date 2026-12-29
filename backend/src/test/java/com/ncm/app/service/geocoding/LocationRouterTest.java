package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.ncm.app.dto.location.CrossStreets;
import com.ncm.app.dto.location.GeocodingFailure;
import com.ncm.app.dto.location.GeocodingFailureReason;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationForm;
import com.ncm.app.util.Coordinates;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class LocationRouterTest {

  private final GeocodingService geocodingService = mock(GeocodingService.class);
  private final LocationRouter router =
      new LocationRouter(geocodingService, JsonMapper.builder().build());

  @ParameterizedTest
  @ValueSource(strings = {"39.1, -94.5", " 39.1 -94.5 ", "39°6'0\"N 94°30'0\"W"})
  void AC9_recognisesCoordinates(String input) {
    router.convertLocation(input);

    verify(geocodingService).convertCoordinates(input.strip(), Coordinates.toPoint(39.1, -94.5));
    verifyNoMoreInteractions(geocodingService);
  }

  @Test
  void AC9_coordinatesOutOfRangeAreStillCoordinates() {
    router.convertLocation("95, 200");

    verify(geocodingService).convertCoordinates("95, 200", Coordinates.toPoint(95, 200));
    verifyNoMoreInteractions(geocodingService);
  }

  @ParameterizedTest
  @ValueSource(strings = {"EM28", "em28qx", "FN31PR21"})
  void AC9_recognisesAGridSquare(String input) {
    router.convertLocation(input);

    verify(geocodingService).convertGridSquare(input);
    verifyNoMoreInteractions(geocodingService);
  }

  @ParameterizedTest
  @ValueSource(strings = {"filled.count.soap", "///filled.count.soap", "größe.übung.straße"})
  void AC9_recognisesAWhat3wordsAddress(String input) {
    router.convertLocation(input);

    // Only once: one that isn't found is reported, and not looked up as a street address.
    verify(geocodingService).convertWhat3Words(input);
    verifyNoMoreInteractions(geocodingService);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "FM 18, Austin TX",
        "100 Black and White Rd",
        "220 SE Green St, Lee's Summit MO 64063",
        "100 N 200 W, Provo UT",
        "EM28 Rd",
        "Douglas & Tudor",
        "64081",
        "filled count soap",
      })
  void AC9_everythingElseIsAStreetAddress(String input) {
    router.convertLocation(input);

    verify(geocodingService).convertAddress(input);
    verifyNoMoreInteractions(geocodingService);
  }

  @Test
  void AC9_recognisesCrossStreets() {
    String json = "{\"streets\":[\"Douglas\",\"Tudor\"], \"city\": \"Lee's Summit\"}";

    router.convertLocation(json);

    verify(geocodingService)
        .convertCrossStreets(json, new CrossStreets(List.of("Douglas", "Tudor"), "Lee's Summit"));
    verifyNoMoreInteractions(geocodingService);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{",
        "{\"streets\":",
        "{\"streets\": \"Douglas\"}",
        "{\"streets\": {\"a\": 1}}",
        "{\"streets\": [[\"Douglas\"]]}",
        "{\"city\": \"Lee's Summit\"} and more",
        "{Douglas}",
      })
  void AC10_unreadableJsonIsAFailedResult(String input) {
    assertRefused(input, LocationForm.CROSS_STREET);
  }

  @Test
  void AC10_emptyOrOverlongInputIsAFailedResult() {
    assertRefused("", LocationForm.STREET_ADDRESS);
    assertRefused("a".repeat(501), LocationForm.STREET_ADDRESS);
    assertRefused("{\"city\": \"" + "a".repeat(500) + "\"}", LocationForm.STREET_ADDRESS);
    assertRefused("{\"a\":".repeat(100_000), LocationForm.STREET_ADDRESS);
  }

  private void assertRefused(String input, LocationForm form) {
    GeocodingResult result = router.convertLocation(input);

    assertThat(result.input()).isEqualTo(input);
    assertThat(result.hasCoordinates()).isFalse();
    assertThat(result.failures())
        .containsExactly(new GeocodingFailure(form, GeocodingFailureReason.NOT_FOUND));
    verifyNoInteractions(geocodingService);
  }
}
