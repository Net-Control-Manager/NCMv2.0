package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether a text has the form that the callsign of every Station has, with or without an FCC
 * license: 3 to 20 letters, digits and hyphens, not only hyphens. Expects callsigns as {@code
 * Callsigns.normalize} writes them.
 */
public final class StationCallsignValidator {

  private static final Pattern ALLOWED = Pattern.compile("(?=.*[A-Z0-9])[A-Z0-9-]{3,20}");

  private StationCallsignValidator() {}

  public static boolean isValid(String callsign) {
    return callsign != null && ALLOWED.matcher(callsign).matches();
  }
}
