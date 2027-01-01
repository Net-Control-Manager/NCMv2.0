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
  void A31_AC6_refusesMoreTextAroundTheObjectAndEndlessNesting() {
    assertRefused(POINT + "{}");
    assertRefused("\uFEFF" + POINT);
    assertRefused("[".repeat(100_000));
  }

  /** PostgreSQL writes the first ones out, and refuses the others. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "1e131000",
        "1e-16000",
        "1e100",
        "0e999",
        "1e200000",
        "1e999999999",
        "-1e99999999999"
      })
  void A31_AC6_refusesANumberThatIsHugeWhenWrittenOut(String number) {
    assertRefused(POINT.replace("-94.38", number));
    assertRefusedAnywhere(number);
  }

  @Test
  void A31_AC6_refusesANumberWithMoreThan100Digits() {
    assertThat(GeoJsonValidator.isValid(withNote("1".repeat(100)))).isTrue();
    assertRefusedAnywhere("1".repeat(101));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\\u0000", "\\ud800", "\\udc00", "\\udc00\\ud800"})
  void A31_AC6_refusesCharactersThatTheDatabaseCannotStore(String character) {
    assertRefusedAnywhere("\"" + character + "\"");
    assertRefused(POINT.replace("\"name\"", "\"" + character + "\": 1, \"name\""));
  }

  /** Also if the other half is there, but written in the other way. */
  @Test
  void A31_AC6_refusesAHalfCharacterThatIsNotEscaped() {
    String half = String.valueOf((char) 0xD83D);

    assertRefusedAnywhere("\"" + half + "\"");
    assertRefusedAnywhere("\"" + half + "\\ude00\"");
  }

  @Test
  void A31_AC6_refusesATooLongTextAlsoIfItIsOnlySpaces() {
    assertThat(GeoJsonValidator.isValid(POINT + " ".repeat(100_000 - POINT.length()))).isTrue();
    assertRefused(POINT + " ".repeat(100_001 - POINT.length()));
  }

  /** The text itself is short enough, but not what the database makes of it. */
  @Test
  void A31_AC6_refusesATextThatIsTooLongWhenStored() {
    assertRefused(withNote("[" + "1e99,".repeat(1_000) + "0]"));
    assertRefused(withNote("[" + "0,".repeat(40_000) + "0]"));
  }

  /** In a property, and in one that a second one with the same name replaces. */
  private static void assertRefusedAnywhere(String value) {
    assertRefused(withNote(value));
    assertRefused(withNote(value + ", \"note\": 1"));
  }

  private static String withNote(String value) {
    return POINT.replace("{\"name\"", "{\"note\": " + value + ", \"name\"");
  }

  /** Also checks that the test changed something. */
  private static void assertRefused(String geoJson) {
    assertThat(geoJson).isNotEqualTo(POINT);
    assertThat(GeoJsonValidator.isValid(geoJson)).isFalse();
  }
}
