package com.ncm.app.dto.account;

/** The rule for phone numbers in requests: digits and the usual signs between them. */
final class PhoneNumbers {

  static final String PATTERN = "[+(\\d][\\d ().-]{4,29}";
  static final String MESSAGE = "must be a phone number";

  private PhoneNumbers() {}
}
