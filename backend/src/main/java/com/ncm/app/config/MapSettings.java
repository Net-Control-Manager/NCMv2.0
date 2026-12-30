package com.ncm.app.config;

import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where maps get their images (spec A2.7 AC17).
 *
 * @param tileServer only the origin, because nginx puts the same setting into the
 *     Content-Security-Policy
 */
@ConfigurationProperties("ncm.map")
public record MapSettings(String tileServer) {

  private static final Pattern ORIGIN = Pattern.compile("https://[a-z0-9.-]+(:\\d+)?");

  public MapSettings {
    if (!ORIGIN.matcher(tileServer).matches()) {
      throw new IllegalArgumentException(
          "ncm.map.tile-server must be like https://tile.example.com, without a / at the end");
    }
  }

  /** With the placeholders that Leaflet fills in. */
  public String tileUrl() {
    return tileServer + "/{z}/{x}/{y}.png";
  }
}
