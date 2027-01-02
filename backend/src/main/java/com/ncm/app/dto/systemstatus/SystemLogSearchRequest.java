package com.ncm.app.dto.systemstatus;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which log lines an Admin looks for (spec A2.7 AC20).
 *
 * @param text any part of the source or the text; empty for all lines
 * @param level missing for all
 */
public record SystemLogSearchRequest(
    @NotNull @PlainText @Size(max = 254) String text, SystemLogLevel level) {

  /** Masked, because an Admin can search for anything, also for personal data. */
  @Override
  public String toString() {
    return "SystemLogSearchRequest[****]";
  }
}
