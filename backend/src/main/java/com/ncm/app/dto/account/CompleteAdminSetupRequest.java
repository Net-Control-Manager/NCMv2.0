package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotBlank;

/**
 * What a new Admin must enter before they can do anything else (spec A2.2 AC2).
 *
 * @param newPassword needed only if the Admin was given their password
 * @param code the first code from the authenticator app they just set up
 */
public record CompleteAdminSetupRequest(
    SecretValue newPassword,
    @NotBlank String firstName,
    @NotBlank String lastName,
    @NotBlank String code) {

  /** Masked, because it holds a code and personal data. */
  @Override
  public String toString() {
    return "CompleteAdminSetupRequest[****]";
  }
}
