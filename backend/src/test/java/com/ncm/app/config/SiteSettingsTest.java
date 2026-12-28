package com.ncm.app.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class SiteSettingsTest {

  @Test
  void givesTheFullAddressOfAPage() {
    assertThat(new SiteSettings("ncm.example.com").addressOf("/login"))
        .isEqualTo("https://ncm.example.com/login");
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "https://ncm.example.com", "ncm.example.com/", "a@b.example.com"})
  void refusesAnythingButADomain(String domain) {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new SiteSettings(domain))
        .withMessageStartingWith("NCM_DOMAIN");
  }
}
