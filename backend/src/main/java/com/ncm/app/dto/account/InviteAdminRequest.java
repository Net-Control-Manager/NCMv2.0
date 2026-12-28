package com.ncm.app.dto.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Adds an Admin (spec A2.2 AC6). They enter their own name and password. */
public record InviteAdminRequest(@NotBlank @Email @Size(max = 254) String email) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "InviteAdminRequest[****]";
  }
}
