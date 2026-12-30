package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * For the banner that an Admin sees while acting as a User (spec A2.7 AC10).
 *
 * @param secondsLeft until it ends by itself. Not a time, because the browser's clock may be wrong
 */
public record ImpersonationResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String userEmail,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long secondsLeft) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ImpersonationResponse[****]";
  }
}
