package com.ncm.app.dto.station;

import java.util.UUID;

/**
 * The Station that a request acts as. It has exactly one of the two IDs.
 *
 * @param temporaryStationId for a Station without an FCC license
 */
public record CurrentStation(Long stationId, UUID temporaryStationId, String callsign) {}
