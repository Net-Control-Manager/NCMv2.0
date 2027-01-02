package com.ncm.app.dto.systemstatus;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which errors an Admin looks for (spec A2.7 AC22).
 *
 * @param text any part of the subject or the detail; empty for all errors
 * @param kind missing for all
 * @param isSolved missing for both
 */
public record SystemErrorSearchRequest(
    @NotNull @PlainText @Size(max = 254) String text, SystemErrorKind kind, Boolean isSolved) {

  /** Masked, because an Admin can search for anything, also for personal data. */
  @Override
  public String toString() {
    return "SystemErrorSearchRequest[****]";
  }
}
