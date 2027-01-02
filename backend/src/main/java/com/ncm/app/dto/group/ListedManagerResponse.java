package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A manager of a Group as an Admin sees them, who may also see the address (spec A3.7 AC2).
 *
 * @param id only for this Group, and another one if they are removed and added again
 * @param callsign of their active Station, missing if they have none
 * @param firstName may be missing; for a club, its whole name
 * @param isSuspended whether they can't log in now, so they don't count as an active manager
 */
public record ListedManagerResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    String callsign,
    String firstName,
    String lastName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isSuspended) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ListedManagerResponse[****]";
  }
}
