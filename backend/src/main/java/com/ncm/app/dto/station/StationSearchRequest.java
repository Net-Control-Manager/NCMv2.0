package com.ncm.app.dto.station;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which Stations an Admin looks for (spec A2.7 AC14). Everything but the text can be missing, for
 * all.
 *
 * @param text any part of the callsign, the shown name or the one on the license; empty for all
 *     Stations
 */
public record StationSearchRequest(
    @NotNull @PlainText @Size(max = 254) String text,
    ListedStationKind kind,
    StationStatus status,
    Boolean isLocationMissing) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "StationSearchRequest[****]";
  }
}
