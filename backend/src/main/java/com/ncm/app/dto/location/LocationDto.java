package com.ncm.app.dto.location;

import org.locationtech.jts.geom.Point;

/**
 * A location in every form (spec A2.4 §3.3). A form that isn't known is null.
 *
 * @param latLong the primary form; {@code x} is the longitude and {@code y} the latitude
 * @param streetAddress number and street only
 * @param gridSquare the Maidenhead grid square
 * @param crossStreet the nearest crossing, such as "Douglas St & Tudor Rd"
 */
public record LocationDto(
    Point latLong,
    String streetAddress,
    String city,
    String county,
    String state,
    String crossStreet,
    String what3words,
    String gridSquare) {

  public static final LocationDto UNKNOWN =
      new LocationDto(null, null, null, null, null, null, null, null);

  /** Masked, because a location never belongs in a log. */
  @Override
  public String toString() {
    return "LocationDto[****]";
  }
}
