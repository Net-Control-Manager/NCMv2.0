package com.ncm.app.dto.station;

/**
 * A Station with an FCC license.
 *
 * @param id the FCC ID of the license
 * @param firstName for a club, its whole name
 * @param isLocationMissing whether its address couldn't be found, so a net page can warn the Net
 *     Operators (spec A2.4 AC16)
 */
public record StationResponse(
    long id, String callsign, String firstName, String lastName, boolean isLocationMissing) {}
