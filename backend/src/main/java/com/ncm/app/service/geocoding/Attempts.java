package com.ncm.app.service.geocoding;

import com.ncm.app.dto.location.GeocodingFailure;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.location.LocationForm;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** The lookups for one location. Remembers and logs which ones failed (spec A2.4 AC10, AC12). */
@Slf4j
@RequiredArgsConstructor
class Attempts {

  private final String input;
  private final List<GeocodingFailure> failures = new ArrayList<>();

  /** The result for something that can't be a location, so no service is asked. */
  static GeocodingResult refuse(String input, LocationForm form) {
    Attempts attempts = new Attempts(input);
    attempts.addFailure(form, LookupFailedException.notFound());
    return attempts.toResult(LocationDto.UNKNOWN);
  }

  <T> Optional<T> lookUp(LocationForm form, Supplier<T> lookup) {
    try {
      return Optional.of(lookup.get());
    } catch (LookupFailedException exception) {
      addFailure(form, exception);
      return Optional.empty();
    }
  }

  GeocodingResult toResult(LocationDto location) {
    return new GeocodingResult(input, location, failures);
  }

  private void addFailure(LocationForm form, LookupFailedException exception) {
    log.warn("Geocoding failed: {} is {} ({})", form, exception.getReason(), exception.getAnswer());
    failures.add(new GeocodingFailure(form, exception.getReason()));
  }
}
