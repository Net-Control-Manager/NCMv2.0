package com.ncm.app.util;

import java.util.Locale;

public final class Callsigns {

  private Callsigns() {}

  /** One way to write a callsign, so typing it differently still finds the same station. */
  public static String normalize(String callsign) {
    return callsign.strip().toUpperCase(Locale.ROOT);
  }
}
