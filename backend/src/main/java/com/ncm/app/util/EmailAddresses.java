package com.ncm.app.util;

import java.net.IDN;
import java.text.Normalizer;
import java.util.Locale;

public final class EmailAddresses {

  private EmailAddresses() {}

  /** One way to write an address, so typing it differently still finds the same account. */
  public static String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }

  /**
   * Goes further than {@link #normalize}: also the same for other Unicode forms of a letter and for
   * both ways to write an international domain. Only for counting. It can join two different
   * addresses, so never use it to find an account or to send an email.
   */
  public static String unifySpelling(String email) {
    String address = normalize(Normalizer.normalize(email, Normalizer.Form.NFKC));
    int domainStart = address.lastIndexOf('@') + 1;
    return address.substring(0, domainStart) + IDN.toASCII(address.substring(domainStart));
  }
}
