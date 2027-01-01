package com.ncm.app.model.station;

/**
 * Which Stations an Admin looks for. Null means any.
 *
 * @param partOfCallsign as {@code Callsigns.normalize} writes it
 * @param partOfName in any case
 * @param kind the name of a {@code ListedStationKind}
 * @param status the name of a {@code StationStatus}
 */
public record StationListFilter(
    String partOfCallsign,
    String partOfName,
    String kind,
    String status,
    Boolean isLocationMissing) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "StationListFilter[****]";
  }
}
