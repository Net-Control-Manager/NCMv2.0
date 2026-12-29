package com.ncm.app.util.validators;

import com.ncm.app.util.PhoneNumbers;
import java.util.regex.Pattern;

/**
 * Whether something is a valid phone number of any country (spec A2.4 AC3). A number without {@code
 * +} counts as a US number.
 */
public final class PhoneNumberValidator {

  /** The library finds a number inside other text too, but here it must be the whole text. */
  private static final Pattern START = Pattern.compile("[+(\\d]");

  private PhoneNumberValidator() {}

  public static boolean isValid(String phoneNumber) {
    return phoneNumber != null
        && START.matcher(phoneNumber).lookingAt()
        && PhoneNumbers.isValid(phoneNumber);
  }
}
