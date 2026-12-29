package com.ncm.app.dto.location;

import java.util.List;

/**
 * Two streets that cross, as the pages send them (spec A2.4 §3.3). Any part can be missing, because
 * it is read from what someone typed.
 */
public record CrossStreets(List<String> streets, String city) {

  /** Masked, because it is a location. */
  @Override
  public String toString() {
    return "CrossStreets[****]";
  }
}
