package com.ncm.app.dto.login;

/**
 * What an authenticator app needs: the secret to type in, and the same as an address for a QR code.
 */
public record TotpSetupResponse(String secret, String setupUri) {

  /** Masked, because the secret gives access. */
  @Override
  public String toString() {
    return "TotpSetupResponse[****]";
  }
}
