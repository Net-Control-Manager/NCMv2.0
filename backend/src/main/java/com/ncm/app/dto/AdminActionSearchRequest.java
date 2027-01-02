package com.ncm.app.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which Admin actions an Admin looks for (spec A2.7 AC24).
 *
 * @param text any part of the action, or of the name or address of the Admin who did it; empty for
 *     all actions
 */
public record AdminActionSearchRequest(@NotNull @PlainText @Size(max = 254) String text) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "AdminActionSearchRequest[****]";
  }
}
