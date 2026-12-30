package com.ncm.app.dto.station;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Where a Station is (spec A2.7 AC17). Everything that is missing isn't known.
 *
 * @param latitude missing, like the longitude, if the Station has no location
 * @param city of the address on the FCC license, like the state and the ZIP code
 * @param isLocationTyped whether an Admin typed the location
 * @param mapTileUrl the address of a map's images, with Leaflet's placeholders
 */
public record StationLocationResponse(
    Double latitude,
    Double longitude,
    String gridSquare,
    String what3words,
    String county,
    String city,
    String state,
    String zip,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isLocationTyped,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String mapTileUrl) {

  /** Masked, because it holds a location. */
  @Override
  public String toString() {
    return "StationLocationResponse[****]";
  }
}
