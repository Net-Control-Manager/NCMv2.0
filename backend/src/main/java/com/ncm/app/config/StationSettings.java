package com.ncm.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Protects the quota of the address services (spec A2.5 AC16).
 *
 * @param lookupsPerDay after this many new Stations within 24 hours, further ones are created
 *     without looking up their address
 */
@ConfigurationProperties("ncm.stations")
public record StationSettings(int lookupsPerDay) {

  public StationSettings {
    if (lookupsPerDay < 0) {
      throw new IllegalArgumentException("ncm.stations.lookups-per-day can't be negative");
    }
  }
}
