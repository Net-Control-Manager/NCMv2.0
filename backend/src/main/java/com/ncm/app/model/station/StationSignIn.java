package com.ncm.app.model.station;

import java.time.Instant;
import java.util.UUID;

/** A working {@link StationToken}, with the callsign of its Station. */
public record StationSignIn(
    UUID id,
    Long stationId,
    UUID temporaryStationId,
    String callsign,
    Instant createdAt,
    Instant lastUsedAt) {}
