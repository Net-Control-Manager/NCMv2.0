package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.ValidPhoneNumber;
import jakarta.validation.constraints.NotNull;

/**
 * What someone enters after opening their sign-up link (spec A2.2 AC9).
 *
 * @param token the part of the link after {@code #}
 * @param phoneNumber optional
 */
public record CompleteSignUpRequest(
    @NotNull SecretValue token,
    @NotNull SecretValue password,
    @ValidPhoneNumber String phoneNumber) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "CompleteSignUpRequest[****]";
  }
}
