package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Connects a Station to the User's account (spec A2.5 §3.1).
 *
 * @param callsign capitals and spaces around it don't matter
 * @param address the street address on the FCC license, or the PO box if it has only that
 */
public record ClaimStationRequest(
    @NotNull @Size(max = 100) String callsign, @NotNull @Size(max = 200) String address) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ClaimStationRequest[****]";
  }
}
