package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/** An open invitation as the managers of the Group see it (spec A3.3 AC4). */
public record ManagerInvitationResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant expiresAt) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ManagerInvitationResponse[****]";
  }
}
