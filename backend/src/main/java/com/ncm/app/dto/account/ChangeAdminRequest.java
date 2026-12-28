package com.ncm.app.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * An Admin's new name and phone number (spec A2.2 AC6). The email address has its own request.
 *
 * @param phoneNumber missing to remove the number
 */
public record ChangeAdminRequest(
    @NotBlank String firstName,
    @NotBlank String lastName,
    @Pattern(regexp = PhoneNumbers.PATTERN, message = PhoneNumbers.MESSAGE) String phoneNumber) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ChangeAdminRequest[****]";
  }
}
