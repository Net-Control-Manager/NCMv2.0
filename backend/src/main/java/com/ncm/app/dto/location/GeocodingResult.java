package com.ncm.app.dto.location;

import java.util.List;

/**
 * What came out of converting a location (spec A2.4 AC10).
 *
 * @param input as it was typed or received
 * @param location the forms that did work; without coordinates, nothing is known
 * @param failures empty if every form is known
 */
public record GeocodingResult(String input, LocationDto location, List<GeocodingFailure> failures) {

  public GeocodingResult {
    failures = List.copyOf(failures);
  }

  public boolean hasCoordinates() {
    return location.latLong() != null;
  }

  /** Masked, because it holds a location. */
  @Override
  public String toString() {
    return "GeocodingResult[****, " + failures + "]";
  }
}
