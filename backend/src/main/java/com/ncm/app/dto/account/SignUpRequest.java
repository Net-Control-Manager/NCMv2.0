package com.ncm.app.dto.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Asks for a link to sign up with (spec A2.2 AC8). 254 characters is the longest address. */
public record SignUpRequest(@NotBlank @Email @Size(max = 254) String email) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "SignUpRequest[****]";
  }
}
