package com.ncm.app.dto.group;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which Groups an Admin looks for (spec A3.7 AC1).
 *
 * @param text any part of the name or callsign of the Group, or of the callsign, name or email
 *     address of a manager; empty for all Groups
 * @param groupType the whole name of a Group Type, ignoring capitals; missing for all
 * @param isDeleted missing for both
 * @param isWithoutActiveManager whether nobody can manage it now, because every manager's account
 *     is suspended or deleted; missing for both
 */
public record GroupSearchRequest(
    @NotNull @PlainText @Size(max = 254) String text,
    @PlainText @Size(max = 50) String groupType,
    Boolean isDeleted,
    Boolean isWithoutActiveManager) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "GroupSearchRequest[****]";
  }
}
