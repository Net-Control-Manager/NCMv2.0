package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * What an Admin did (spec A2.7 AC24).
 *
 * @param action in words
 * @param admin the name and address of the Admin
 * @param subject what was changed: an Admin, a service key, or an ID
 * @param detail more about it, if there is more
 */
public record AdminActionResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant happenedAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String action,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String admin,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subject,
    String detail) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "AdminActionResponse[****]";
  }
}
