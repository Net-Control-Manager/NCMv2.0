package com.ncm.app.dto.account;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What a User sees of their own account. The session says which kinds of 2FA are on.
 *
 * @param phoneNumber missing if the User gave none
 * @param isDarkMode whether Night mode is on; missing until the User chooses
 */
public record AccountResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
    String phoneNumber,
    Boolean isDarkMode) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "AccountResponse[****]";
  }
}
