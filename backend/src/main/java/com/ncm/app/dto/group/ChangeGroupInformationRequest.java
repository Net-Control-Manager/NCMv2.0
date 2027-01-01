package com.ncm.app.dto.group;

import com.ncm.app.dto.PlainText;
import com.ncm.app.dto.RequiredLine;
import com.ncm.app.dto.ValidWebAddress;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Everything about a Group that isn't a list or a picture (spec A3.3 AC2).
 *
 * @param groupType the name of a Group Type, chosen or typed
 * @param callsign in any form
 * @param website empty removes it
 * @param description empty removes it
 * @param version of the Group that the User changed (AC6)
 */
public record ChangeGroupInformationRequest(
    @RequiredLine @Size(max = 100) String name,
    @RequiredLine @Size(max = 50) String groupType,
    @RequiredLine @Size(max = 20) String callsign,
    @ValidWebAddress @Size(max = 500) String website,
    @PlainText @Size(max = 2000) String description,
    @NotNull Long version) {

  /** The part that Admins can change too. */
  public ChangeGroupNamesRequest names() {
    return new ChangeGroupNamesRequest(name, groupType, callsign, version);
  }

  /** Masked, because it holds a callsign and free text. */
  @Override
  public String toString() {
    return "ChangeGroupInformationRequest[****]";
  }
}
