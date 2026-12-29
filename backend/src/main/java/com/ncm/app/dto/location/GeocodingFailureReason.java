package com.ncm.app.dto.location;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Why a location couldn't be converted (spec A2.4 AC10). */
@Getter
@RequiredArgsConstructor
public enum GeocodingFailureReason {
  NOT_FOUND("The address wasn't found."),
  SERVICE_UNAVAILABLE("The address service didn't answer, or refused the request."),
  KEY_MISSING("The key of the address service is missing.");

  /** For Admins. Names no location. */
  private final String description;
}
