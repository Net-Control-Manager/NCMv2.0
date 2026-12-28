package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * What someone enters after opening their sign-up link (spec A2.2 AC9).
 *
 * @param token the part of the link after {@code #}
 * @param phoneNumber optional; digits and the usual signs between them
 */
public record CompleteSignUpRequest(
    @NotNull SecretValue token,
    @NotNull SecretValue password,
    @Pattern(regexp = "[+(\\d][\\d ().-]{4,29}", message = "must be a phone number")
        String phoneNumber) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "CompleteSignUpRequest[****]";
  }
}
