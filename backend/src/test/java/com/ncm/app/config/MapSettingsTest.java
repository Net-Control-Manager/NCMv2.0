package com.ncm.app.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MapSettingsTest {

  @Test
  void AC17_theImagesComeFromTheServerInTheSettings() {
    assertThat(new MapSettings("https://tiles.example:8443").tileUrl())
        .isEqualTo("https://tiles.example:8443/{z}/{x}/{y}.png");
  }

  /** nginx puts the same text into the Content-Security-Policy. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "https://tiles.example/",
        "http://tiles.example",
        "https://*.example",
        "https://tiles.example; script-src *"
      })
  void AC17_anythingButAServerIsRefused(String tileServer) {
    assertThatThrownBy(() -> new MapSettings(tileServer))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
