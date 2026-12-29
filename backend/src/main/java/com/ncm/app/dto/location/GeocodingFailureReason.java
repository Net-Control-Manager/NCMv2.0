package com.ncm.app.dto.location;

/** Why a location couldn't be converted (spec A2.4 AC10). */
public enum GeocodingFailureReason {
  NOT_FOUND,
  SERVICE_UNAVAILABLE,
  KEY_MISSING
}
