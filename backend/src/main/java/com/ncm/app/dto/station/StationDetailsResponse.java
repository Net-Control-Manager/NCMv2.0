package com.ncm.app.dto.station;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What a User sees of their own Station. Everything that is missing isn't known or wasn't entered.
 *
 * @param licenseFirstName as on the FCC license; for a club, its whole name
 * @param changedFirstName shown instead of the one on the license
 * @param email independent of the account's address, like the phone number
 * @param version to send with a change, so that it never overwrites a change made meanwhile
 */
public record StationDetailsResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    String licenseFirstName,
    String licenseLastName,
    String changedFirstName,
    String changedLastName,
    String district,
    String email,
    String phoneNumber,
    String credentials,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "StationDetailsResponse[****]";
  }
}
