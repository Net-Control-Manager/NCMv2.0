package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotNull;

/**
 * Looks up the address on the FCC license again (spec A2.7 AC15).
 *
 * @param version of the Station that the Admin saw
 */
public record ResetStationLocationRequest(@NotNull Long version) {}
