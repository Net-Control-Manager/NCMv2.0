package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class GeoJsonValidatorTest {

  private static final String POINT =
      """
      {"type": "Feature", "properties": {"name": "Repeater"},
       "geometry": {"type": "Point", "coordinates": [-94.38, 38.91]}}
      """;

  @Test
  void A31_AC6_acceptsANamedPoint() {
    assertThat(GeoJsonValidator.isValid(POINT)).isTrue();
  }

  @Test
  void A31_AC6_acceptsANamedArea() {
    assertThat(
            GeoJsonValidator.isValid(
                """
                {"type": "Feature", "properties": {"name": "Search zone", "note": "North"},
                 "geometry": {"type": "Polygon", "coordinates": [[[0, 0], [1, 0], [1, 1], [0, 0]]]}}
                """))
        .isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"", "{}", "{\"name\": \"\"}", "{\"name\": \"  \"}", "{\"name\": 5}", "[]"})
  void A31_AC6_refusesAMissingName(String properties) {
    assertRefused(
        properties.isEmpty()
            ? POINT.replace("\"properties\": {\"name\": \"Repeater\"},", "")
            : POINT.replace("{\"name\": \"Repeater\"}", properties));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"Circle\"", "\"point\"", "null", "7", "\"GeometryCollection\""})
  void A31_AC6_refusesAMissingOrUnknownGeometryType(String type) {
    assertRefused(POINT.replace("\"Point\"", type));
    assertRefused(POINT.replace("\"type\": \"Point\", ", ""));
  }

  @ParameterizedTest
  @ValueSource(strings = {"[]", "null", "{}", "\"-94.38, 38.91\""})
  void A31_AC6_refusesMissingCoordinates(String coordinates) {
    assertRefused(POINT.replace("[-94.38, 38.91]", coordinates));
    assertRefused(POINT.replace(", \"coordinates\": [-94.38, 38.91]", ""));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"Point\"", "\"FeatureCollection\"", "null"})
  void A31_AC6_refusesWhatIsNoFeature(String type) {
    assertRefused(POINT.replace("\"Feature\"", type));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {"Repeater", "[]", "null", "{\"type\": \"Feature\"", "{'type': 'Feature'}"})
  void A31_AC6_refusesWhatIsNoJsonObject(String geoJson) {
    assertThat(GeoJsonValidator.isValid(geoJson)).isFalse();
  }

  @Test
  void A31_AC6_refusesMoreTextAfterTheObjectAndEndlessNesting() {
    assertRefused(POINT + "{}");
    assertRefused("[".repeat(100_000));
  }

  /** Also checks that the test changed something. */
  private static void assertRefused(String geoJson) {
    assertThat(geoJson).isNotEqualTo(POINT);
    assertThat(GeoJsonValidator.isValid(geoJson)).isFalse();
  }
}
