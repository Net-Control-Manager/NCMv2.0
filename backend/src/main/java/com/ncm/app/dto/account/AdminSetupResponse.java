package com.ncm.app.dto.account;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What an Admin needs for their setup (spec A2.2 AC2): the authenticator app's secret, and the same
 * as an address for a QR code.
 *
 * @param needsNewPassword false for an invited Admin, who has already chosen their own
 */
public record AdminSetupResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String secret,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String setupUri,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean needsNewPassword) {

  /** Masked, because the secret gives access. */
  @Override
  public String toString() {
    return "AdminSetupResponse[****]";
  }
}
