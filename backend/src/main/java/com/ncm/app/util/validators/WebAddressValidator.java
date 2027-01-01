package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether something is the address of a website, which NCM can show as a link (spec A3.1 §6). A
 * link may never start with anything else, because {@code javascript:} would run as a script.
 */
public final class WebAddressValidator {

  private static final Pattern WEB_ADDRESS =
      Pattern.compile("https?://[^\\s\\p{Cntrl}/?#][^\\s\\p{Cntrl}]*+", Pattern.CASE_INSENSITIVE);

  private WebAddressValidator() {}

  public static boolean isValid(String address) {
    return address != null && WEB_ADDRESS.matcher(address).matches();
  }
}
