package com.ncm.app.dto.location;

/** One form of a location that is missing, and why (spec A2.4 AC10). */
public record GeocodingFailure(LocationForm form, GeocodingFailureReason reason) {}
