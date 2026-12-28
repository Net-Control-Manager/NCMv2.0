package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * What a new Admin must enter before they can do anything else (spec A2.2 AC2).
 *
 * @param code the first code from the authenticator app they just set up
 */
public record CompleteAdminSetupRequest(
    @NotNull SecretValue newPassword,
    @NotBlank String firstName,
    @NotBlank String lastName,
    @NotBlank String code) {

  /** Masked, because it holds a code and personal data. */
  @Override
  public String toString() {
    return "CompleteAdminSetupRequest[****]";
  }
}
