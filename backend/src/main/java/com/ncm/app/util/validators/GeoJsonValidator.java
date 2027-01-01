package com.ncm.app.util.validators;

import java.math.BigDecimal;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Whether something is a GeoJSON Feature with a name and one geometry, as a POI needs it (spec A3.1
 * AC6), and whether PostgreSQL can store it. Doesn't look at what the coordinates mean.
 */
public final class GeoJsonValidator {

  private static final JsonMapper JSON = JsonMapper.shared();

  /** All kinds that have coordinates of their own. */
  private static final Set<String> GEOMETRY_TYPES =
      Set.of("Point", "MultiPoint", "LineString", "MultiLineString", "Polygon", "MultiPolygon");

  /** As in the CHECK of the table group_poi. */
  private static final int MAX_LENGTH = 100_000;

  /** PostgreSQL writes every number out: 1e131000 would become 131,001 digits. */
  private static final int MAX_DIGITS = 100;

  private GeoJsonValidator() {}

  public static boolean isValid(String geoJson) {
    return geoJson != null
        && geoJson.length() <= MAX_LENGTH
        && isStorableText(geoJson)
        && isStorable(geoJson)
        && isNamedFeature(parse(geoJson));
  }

  /**
   * Reads every part of the document, also one that a second part with the same name replaces:
   * PostgreSQL reads those too.
   */
  private static boolean isStorable(String geoJson) {
    try (JsonParser parser = JSON.createParser(geoJson)) {
      int storedLength = 0;
      while (parser.nextToken() != null) {
        if (!isStorablePart(parser)) {
          return false;
        }
        storedLength += storedLength(parser);
      }
      return storedLength <= MAX_LENGTH;
    } catch (JacksonException | NumberFormatException exception) {
      return false;
    }
  }

  private static boolean isStorablePart(JsonParser part) {
    return switch (part.currentToken()) {
      case PROPERTY_NAME, VALUE_STRING -> isStorableText(part.getString());
      case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> isShortNumber(part.getDecimalValue());
      default -> true;
    };
  }

  /** PostgreSQL has neither the character 0 nor half characters. */
  private static boolean isStorableText(String text) {
    return text.codePoints()
        .noneMatch(
            character -> character == 0 || Character.getType(character) == Character.SURROGATE);
  }

  /** Doesn't write the number out, because that is what needs the memory. */
  private static boolean isShortNumber(BigDecimal number) {
    return number.precision() + Math.abs((long) number.scale()) <= MAX_DIGITS;
  }

  /** With ", " or ": " after every part, so never less than PostgreSQL counts. */
  private static int storedLength(JsonParser part) {
    String written =
        switch (part.currentToken()) {
          case PROPERTY_NAME, VALUE_STRING -> JSON.writeValueAsString(part.getString());
          case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> part.getDecimalValue().toPlainString();
          default -> part.getString();
        };
    return written.length() + 2;
  }

  private static JsonNode parse(String geoJson) {
    try {
      return JSON.readTree(geoJson);
    } catch (JacksonException exception) {
      return JSON.missingNode();
    }
  }

  private static boolean isNamedFeature(JsonNode feature) {
    JsonNode geometry = feature.path("geometry");
    return "Feature".equals(text(feature.path("type")))
        && !text(feature.path("properties").path("name")).isBlank()
        && GEOMETRY_TYPES.contains(text(geometry.path("type")))
        && isFilledArray(geometry.path("coordinates"));
  }

  /** Empty for anything that isn't a text, such as a number. */
  private static String text(JsonNode node) {
    return node.isString() ? node.stringValue() : "";
  }

  private static boolean isFilledArray(JsonNode node) {
    return node.isArray() && !node.isEmpty();
  }
}
