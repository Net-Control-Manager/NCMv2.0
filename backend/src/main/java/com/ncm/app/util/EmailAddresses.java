package com.ncm.app.util;

import java.util.Locale;

public final class EmailAddresses {

  private EmailAddresses() {}

  /** One way to write an address, so typing it differently still finds the same account. */
  public static String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }
}
