package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A manager as the other managers see them (spec A3.3 §5.3): with the callsign and name of their
 * Station, or with their email address if they have none. Never both.
 *
 * @param id only for this Group, and another one if they are removed and added again
 * @param firstName may be missing; for a club, its whole name
 * @param isYou whether it is the User who asks
 */
public record GroupManagerResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    String callsign,
    String firstName,
    String lastName,
    String email,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isYou) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "GroupManagerResponse[****]";
  }
}
