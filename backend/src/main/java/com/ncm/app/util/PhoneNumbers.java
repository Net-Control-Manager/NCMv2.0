package com.ncm.app.util;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat;
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber;
import java.util.Optional;

public final class PhoneNumbers {

  /** For a number without {@code +} and a country code (spec A2.4 AC3). */
  private static final String DEFAULT_COUNTRY = "US";

  private static final PhoneNumberUtil LIBRARY = PhoneNumberUtil.getInstance();

  private PhoneNumbers() {}

  /** Whether the number exists in the numbering plan of its country. */
  public static boolean isValid(String phoneNumber) {
    return parse(phoneNumber).filter(LIBRARY::isValidNumber).isPresent();
  }

  /**
   * One way to write a number: the international form, which keeps an extension (spec A2.4 AC4).
   *
   * @param phoneNumber a valid number, or null if there is none
   */
  public static String normalize(String phoneNumber) {
    if (phoneNumber == null) {
      return null;
    }
    return parse(phoneNumber)
        .map(number -> LIBRARY.format(number, PhoneNumberFormat.INTERNATIONAL))
        .orElseThrow(() -> new IllegalArgumentException("Not a phone number"));
  }

  private static Optional<PhoneNumber> parse(String phoneNumber) {
    try {
      return Optional.of(LIBRARY.parse(phoneNumber, DEFAULT_COUNTRY));
    } catch (NumberParseException exception) {
      return Optional.empty();
    }
  }
}
