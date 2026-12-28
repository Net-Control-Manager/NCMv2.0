package com.ncm.app.dto.account;

import jakarta.validation.constraints.Pattern;

/**
 * A User's new phone number (spec A2.2 AC14).
 *
 * @param phoneNumber missing to remove the number
 */
public record ChangePhoneNumberRequest(
    @Pattern(regexp = PhoneNumbers.PATTERN, message = PhoneNumbers.MESSAGE) String phoneNumber) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ChangePhoneNumberRequest[****]";
  }
}
