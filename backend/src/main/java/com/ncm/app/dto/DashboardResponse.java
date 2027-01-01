package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/**
 * What Admins see first (spec A2.7 AC19). "New", and the numbers of emails, are about the last 7
 * days.
 *
 * @param users without deleted accounts
 * @param activeStations licensed and temporary ones
 * @param stationsWithoutLocation only licensed ones, because a temporary Station never has one
 * @param missingKeys the External Service Keys that aren't set
 * @param amateurFileDate of the FCC's file; missing before the first import
 */
public record DashboardResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long users,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long newUsers,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long activeStations,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long newActiveStations,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long stationsWithoutLocation,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long stationSignIns,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long newStationSignIns,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long emailsSent,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long emailsFailed,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long openErrors,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ExternalServiceKeyName> missingKeys,
    Instant amateurFileDate,
    Instant gmrsFileDate) {

  public DashboardResponse {
    missingKeys = List.copyOf(missingKeys);
  }
}
