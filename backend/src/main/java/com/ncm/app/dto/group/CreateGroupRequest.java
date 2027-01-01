package com.ncm.app.dto.group;

import com.ncm.app.dto.PlainText;
import com.ncm.app.dto.RequiredLine;
import com.ncm.app.dto.ValidWebAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Everything about a new Group but its logo and further managers (spec A3.2 AC3).
 *
 * @param groupType the name of a Group Type, chosen or typed (AC5)
 * @param callsign in any form (§5.6)
 * @param website optional
 * @param description optional
 * @param frequencies in this order, may be empty
 */
public record CreateGroupRequest(
    @RequiredLine @Size(max = 100) String name,
    @RequiredLine @Size(max = 50) String groupType,
    @RequiredLine @Size(max = 20) String callsign,
    @ValidWebAddress @Size(max = 500) String website,
    @PlainText @Size(max = 2000) String description,
    @NotNull @Size(max = 50) List<@NotNull @Valid GroupFrequencyRequest> frequencies) {

  /** Masked, because it holds a callsign and free text. */
  @Override
  public String toString() {
    return "CreateGroupRequest[****]";
  }
}
