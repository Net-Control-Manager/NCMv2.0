package com.ncm.app.dto.account;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which Users an Admin looks for (spec A2.2 AC7).
 *
 * @param email any part of the address; empty for all Users
 */
public record UserSearchRequest(@NotNull @Size(max = 254) String email) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "UserSearchRequest[****]";
  }
}
