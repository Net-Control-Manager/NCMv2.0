package com.ncm.app.dto.station;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One of the User's own Stations.
 *
 * @param isDeactivated whether it gives no rights now, because its license isn't active (spec A2.5
 *     AC8)
 */
public record ClaimedStationResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) StationKind kind,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isDeactivated) {}
