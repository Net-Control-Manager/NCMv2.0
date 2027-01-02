package com.ncm.app.dto.group;

import com.ncm.app.dto.ChosenOrTypedRequest;
import com.ncm.app.dto.PlainText;
import com.ncm.app.dto.RequiredLine;
import com.ncm.app.dto.ValidWebAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Everything about a Group that isn't a list or a picture (spec A3.3 AC2).
 *
 * @param groupType one that the User can choose, the one that the Group has, or a typed one
 * @param callsign in any form
 * @param website empty removes it
 * @param description empty removes it
 * @param version of the Group that the User changed (AC6)
 */
public record ChangeGroupInformationRequest(
    @RequiredLine @Size(max = 100) String name,
    @NotNull @Valid ChosenOrTypedRequest groupType,
    @RequiredLine @Size(max = 20) String callsign,
    @ValidWebAddress @Size(max = 500) String website,
    @PlainText @Size(max = 2000) String description,
    @NotNull Long version) {

  /** Masked, because it holds a callsign and free text. */
  @Override
  public String toString() {
    return "ChangeGroupInformationRequest[****]";
  }
}
