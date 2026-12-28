package com.ncm.app.dto.login;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What an authenticator app needs: the secret to type in, and the same as an address for a QR code.
 */
public record TotpSetupResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String secret,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String setupUri) {

  /** Masked, because the secret gives access. */
  @Override
  public String toString() {
    return "TotpSetupResponse[****]";
  }
}
