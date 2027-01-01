package com.ncm.app.model.station;

/**
 * A licensed or temporary Station in the Admins' list (spec A2.7 AC14).
 *
 * @param id the FCC ID, or the UUID of a temporary Station
 * @param kind the name of a {@code ListedStationKind}
 * @param firstName the one to show everywhere
 * @param status the name of a {@code StationStatus}
 */
public record ListedStation(
    String id,
    String callsign,
    String kind,
    String firstName,
    String lastName,
    String licenseFirstName,
    String licenseLastName,
    String status,
    boolean isLocationMissing,
    boolean isClaimed,
    long version) {}
