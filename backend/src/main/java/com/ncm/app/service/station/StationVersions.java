package com.ncm.app.service.station;

import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.station.Station;

/** Keeps a change from overwriting one that someone else made first (spec A2.6 AC8). */
final class StationVersions {

  private StationVersions() {}

  /**
   * @param version of the Station that the visitor saw
   */
  static void requireUnchanged(Station station, long version) {
    if (station.getVersion() != version) {
      throw new ConflictException("This Station was changed meanwhile. Load it again.");
    }
  }
}
