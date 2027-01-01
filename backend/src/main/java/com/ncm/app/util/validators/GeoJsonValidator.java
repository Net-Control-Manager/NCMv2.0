package com.ncm.app.util.validators;

import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Whether something is a GeoJSON Feature with a name and one geometry, as a POI needs it (spec A3.1
 * AC6). Doesn't look at the coordinates themselves.
 */
public final class GeoJsonValidator {

  private static final JsonMapper JSON = JsonMapper.shared();

  /** All kinds that have coordinates of their own. */
  private static final Set<String> GEOMETRY_TYPES =
      Set.of("Point", "MultiPoint", "LineString", "MultiLineString", "Polygon", "MultiPolygon");

  private GeoJsonValidator() {}

  public static boolean isValid(String geoJson) {
    return geoJson != null && isNamedFeature(parse(geoJson));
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
