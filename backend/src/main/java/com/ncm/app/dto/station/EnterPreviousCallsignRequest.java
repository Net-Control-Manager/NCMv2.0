package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The callsign that a licensee had before (spec A2.7 AC14).
 *
 * @param version of the licensee's current Station, as the Admin saw it
 */
public record EnterPreviousCallsignRequest(
    @NotBlank @Size(max = 100) String callsign, @NotNull Long version) {}
