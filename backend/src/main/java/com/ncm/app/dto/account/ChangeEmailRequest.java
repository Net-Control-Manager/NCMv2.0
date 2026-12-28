package com.ncm.app.dto.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Asks to use another email address for the account (spec A2.2 AC15). */
public record ChangeEmailRequest(@NotBlank @Email @Size(max = 254) String newEmail) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ChangeEmailRequest[****]";
  }
}
