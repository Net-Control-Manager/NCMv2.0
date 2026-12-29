package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether a callsign has the form that the FCC gives to licenses (spec A2.3 AC1). Use it only where
 * a license is meant: an unlicensed Station may have a callsign of its own choice (AC2). Expects
 * callsigns as {@code Callsigns.normalize} writes them.
 */
public final class CallsignValidator {

  private static final Pattern AMATEUR =
      Pattern.compile("[KNW][0-9][A-Z]{2,3}|(?:A[A-L]|[KNW][A-Z])[0-9][A-Z]{1,3}");

  private static final Pattern GMRS = Pattern.compile("W[A-Z]{3}[0-9]{3}|[KW][A-Z]{2}[0-9]{4}");

  private CallsignValidator() {}

  /** Whether it is an amateur or a GMRS callsign. */
  public static boolean isValid(String callsign) {
    return isAmateur(callsign) || isGmrs(callsign);
  }

  public static boolean isAmateur(String callsign) {
    return callsign != null && AMATEUR.matcher(callsign).matches();
  }

  public static boolean isGmrs(String callsign) {
    return callsign != null && GMRS.matcher(callsign).matches();
  }
}
