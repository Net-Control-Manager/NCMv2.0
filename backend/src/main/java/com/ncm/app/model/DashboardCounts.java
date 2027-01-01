package com.ncm.app.model;

/** Numbers about NCM. "New", and those about emails, are about the time that was asked for. */
public record DashboardCounts(
    long users,
    long newUsers,
    long activeStations,
    long newActiveStations,
    long stationsWithoutLocation,
    long stationSignIns,
    long newStationSignIns,
    long emailsSent,
    long emailsFailed,
    long openErrors) {}
