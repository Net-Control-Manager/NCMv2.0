package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which station tokens an Admin looks for (spec A2.2 AC7).
 *
 * @param callsign any part of the callsign; empty for all tokens
 */
public record StationTokenSearchRequest(@NotNull @Size(max = 100) String callsign) {}
