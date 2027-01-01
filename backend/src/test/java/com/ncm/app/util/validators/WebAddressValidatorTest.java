package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class WebAddressValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"https://example.com", "HTTP://example.com/a?b=c#d", "https://küste.example/ä"})
  void A32_AC3_acceptsAddressesOfWebsites(String address) {
    assertThat(WebAddressValidator.isValid(address)).isTrue();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "example.com",
        "javascript:alert(1)",
        "data:text/html,x",
        "//example.com",
        " https://example.com",
        "https://",
        "https:///path",
        "https://exam ple.com",
        "https://example.com\njavascript:alert(1)",
      })
  void A32_AC3_refusesAnythingElse(String address) {
    assertThat(WebAddressValidator.isValid(address)).isFalse();
  }
}
