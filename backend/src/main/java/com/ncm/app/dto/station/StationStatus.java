package com.ncm.app.dto.station;

/** Whether a Station can take part in nets, as Admins see it. */
public enum StationStatus {
  ACTIVE,
  /** The license or the temporary Station ended, or the callsign has a new holder. */
  DEACTIVATED,
  /** The licensee has a newer license, whose Station replaced this one (spec A2.6). */
  REPLACED
}
