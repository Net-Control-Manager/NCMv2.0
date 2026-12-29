package com.ncm.app.service.geocoding;

import com.ncm.app.dto.location.GeocodingFailureReason;
import lombok.Getter;

/**
 * An external service didn't convert a location. Never carries the exception of the client as its
 * cause, because that one quotes the web address, which holds the location and TomTom's key (spec
 * A2.4 AC12).
 */
@Getter
class LookupFailedException extends RuntimeException {

  private static final String NO_REQUEST = "no request";

  private final GeocodingFailureReason reason;

  /** What was answered: an HTTP status, or why there is none. */
  private final String answer;

  private LookupFailedException(GeocodingFailureReason reason, String answer) {
    super(reason + " (" + answer + ")");
    this.reason = reason;
    this.answer = answer;
  }

  static LookupFailedException notFound(int httpStatus) {
    return new LookupFailedException(GeocodingFailureReason.NOT_FOUND, "HTTP " + httpStatus);
  }

  /** Without asking a service. */
  static LookupFailedException notFound() {
    return new LookupFailedException(GeocodingFailureReason.NOT_FOUND, NO_REQUEST);
  }

  static LookupFailedException keyMissing() {
    return new LookupFailedException(GeocodingFailureReason.KEY_MISSING, NO_REQUEST);
  }

  /** A key is set, but NCM can't use it. Its own log entry says why. */
  static LookupFailedException keyUnreadable() {
    return new LookupFailedException(
        GeocodingFailureReason.SERVICE_UNAVAILABLE, "key can't be read");
  }

  static LookupFailedException unavailable(int httpStatus) {
    return new LookupFailedException(
        GeocodingFailureReason.SERVICE_UNAVAILABLE, "HTTP " + httpStatus);
  }

  static LookupFailedException unavailable() {
    return new LookupFailedException(
        GeocodingFailureReason.SERVICE_UNAVAILABLE, "no usable answer");
  }
}
