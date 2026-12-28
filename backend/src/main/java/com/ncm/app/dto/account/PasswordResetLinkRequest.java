package com.ncm.app.dto.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Asks for a link to choose a new password with (spec A2.2 AC13). */
public record PasswordResetLinkRequest(@NotBlank @Email @Size(max = 254) String email) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "PasswordResetLinkRequest[****]";
  }
}
