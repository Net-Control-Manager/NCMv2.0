package com.ncm.app.dto.group;

import com.ncm.app.dto.RequiredLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * What Admins change of a Group's information (spec A3.7 AC2, AC3).
 *
 * @param groupType the name of the Group Type that the Group has, or of a default one
 * @param callsign in any form
 * @param version of the Group that was changed
 */
public record ChangeGroupNamesRequest(
    @RequiredLine @Size(max = 100) String name,
    @RequiredLine @Size(max = 50) String groupType,
    @RequiredLine @Size(max = 20) String callsign,
    @NotNull Long version) {

  /** Masked, because it holds a callsign and free text. */
  @Override
  public String toString() {
    return "ChangeGroupNamesRequest[****]";
  }
}
