package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Signs this browser in with a callsign (spec A2.5 §3.3, §3.4).
 *
 * @param callsign capitals and spaces around it don't matter
 */
public record StationSignInRequest(@NotNull @Size(max = 100) String callsign) {

  /** Masked, because a callsign names a person. */
  @Override
  public String toString() {
    return "StationSignInRequest[****]";
  }
}
