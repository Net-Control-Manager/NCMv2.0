package com.ncm.app.dto.station;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A Station as Admins see it (spec A2.7 AC14). A temporary one has no names.
 *
 * @param id the FCC ID, or the UUID of a temporary Station
 * @param firstName shown everywhere; for a club, its whole name
 * @param licenseFirstName as on the FCC license
 * @param isLocationMissing always true for a temporary Station
 * @param isClaimed whether it belongs to a User
 * @param version to send with a change, so that it never overwrites a change made meanwhile
 */
public record ListedStationResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ListedStationKind kind,
    String firstName,
    String lastName,
    String licenseFirstName,
    String licenseLastName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) StationStatus status,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isLocationMissing,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isClaimed,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ListedStationResponse[****]";
  }
}
