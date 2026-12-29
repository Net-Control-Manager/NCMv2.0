package com.ncm.app.model.license;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LicenseAddressTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"220 SE Green St", " 220 se green st. ", "220 S.E. GREEN ST", "220  SE-Green St,"})
  void AC2_capitalsSpacesAndPunctuationDoNotMatter(String address) {
    assertThat(licensed("220 SE Green St.", null).matches(address)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"221 SE Green St", "220 SE Green", "220 SE Green Street", "Green", ""})
  void AC3_anotherAddressDoesNotMatch(String address) {
    assertThat(licensed("220 SE Green St", null).matches(address)).isFalse();
  }

  @ParameterizedTest
  @CsvSource({
    "123, PO Box 123",
    "123, P.O. Box 123",
    "123, 123",
    "PO BOX 123, Box 123",
    "12-A, po box 12a"
  })
  void AC2_thePoBoxIsComparedIfThereIsNoStreet(String poBox, String address) {
    assertThat(licensed(null, poBox).matches(address)).isTrue();
  }

  @Test
  void AC2_thePoBoxIsNotEnoughIfThereIsAStreet() {
    assertThat(licensed("220 SE Green St", "123").matches("PO Box 123")).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "-", "PO Box", "PO Box 124"})
  void AC3_nothingMatchesALicenseWithoutAnAddress(String address) {
    assertThat(licensed(null, null).matches(address)).isFalse();
    assertThat(licensed(" - ", " ").matches(address)).isFalse();
    assertThat(licensed(null, "PO Box").matches(address)).isFalse();
  }

  private static LicenseAddress licensed(String street, String poBox) {
    return new LicenseAddress(5, street, poBox);
  }
}
