package com.ncm.app.service.geocoding;

import com.ncm.app.dto.location.CrossStreets;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationForm;
import com.ncm.app.util.CoordinateTexts;
import com.ncm.app.util.validators.GridSquareValidator;
import com.ncm.app.util.validators.What3WordsValidator;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Finds out which form a location has, and has it converted (spec A2.4 AC9). */
@Service
@RequiredArgsConstructor
public class LocationRouter {

  /** Longer than any address or pair of streets. */
  private static final int MAX_LENGTH = 500;

  private final GeocodingService geocodingService;
  private final JsonMapper jsonMapper;

  /**
   * AC9: an address has no fixed form, so everything that has none of the other forms is looked up
   * as one. Never throws for a wrong input (AC10).
   *
   * @param input plain text, or the JSON object of two cross streets
   */
  public GeocodingResult convertLocation(String input) {
    String location = input.strip();
    if (location.isEmpty() || location.length() > MAX_LENGTH) {
      return Attempts.refuse(location, LocationForm.STREET_ADDRESS);
    }
    if (location.startsWith("{")) {
      return convertCrossStreets(location);
    }
    Optional<Point> point = CoordinateTexts.parse(location);
    if (point.isPresent()) {
      return geocodingService.convertCoordinates(location, point.get());
    }
    if (GridSquareValidator.isValid(location)) {
      return geocodingService.convertGridSquare(location);
    }
    if (What3WordsValidator.isValid(location)) {
      return geocodingService.convertWhat3Words(location);
    }
    return geocodingService.convertAddress(location);
  }

  private GeocodingResult convertCrossStreets(String json) {
    try {
      return geocodingService.convertCrossStreets(
          json, jsonMapper.readValue(json, CrossStreets.class));
    } catch (JacksonException exception) {
      // Its message quotes the location, so nothing of it is kept.
      return Attempts.refuse(json, LocationForm.CROSS_STREET);
    }
  }
}
