package com.ncm.app.util.validators;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Whether a Station without an FCC license may have this callsign (spec A2.5 AC18): 3 to 20
 * letters, digits and hyphens, not only hyphens, that nobody can mistake for an FCC callsign.
 * Expects callsigns as {@code Callsigns.normalize} writes them.
 */
public final class TemporaryCallsignValidator {

  private static final Pattern ALLOWED = Pattern.compile("(?=.*[A-Z0-9])[A-Z0-9-]{3,20}");

  private TemporaryCallsignValidator() {}

  public static boolean isValid(String callsign) {
    return callsign != null && ALLOWED.matcher(callsign).matches() && !looksLicensed(callsign);
  }

  /** For example W1AW, W1AW-EOC or W1-AW. */
  private static boolean looksLicensed(String callsign) {
    return CallsignValidator.isValid(callsign.replace("-", ""))
        || Arrays.stream(callsign.split("-")).anyMatch(CallsignValidator::isValid);
  }
}
