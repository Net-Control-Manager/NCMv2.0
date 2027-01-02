package com.ncm.app.dto.account;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which Admins an Admin looks for (spec A2.7 AC2).
 *
 * @param text any part of the address or the name; empty for all Admins
 * @param isSetupComplete missing for both kinds
 */
public record AdminSearchRequest(
    @NotNull @PlainText @Size(max = 254) String text, Boolean isSetupComplete) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "AdminSearchRequest[****]";
  }
}
