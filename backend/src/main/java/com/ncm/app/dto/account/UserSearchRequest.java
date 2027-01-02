package com.ncm.app.dto.account;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which Users an Admin looks for (spec A2.7 AC4).
 *
 * @param text any part of the address, or of the callsign of a Station; empty for all Users
 * @param status missing for all
 */
public record UserSearchRequest(
    @NotNull @PlainText @Size(max = 254) String text, UserStatus status) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "UserSearchRequest[****]";
  }
}
