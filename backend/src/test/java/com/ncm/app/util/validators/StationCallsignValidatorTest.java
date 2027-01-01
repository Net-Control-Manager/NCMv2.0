package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class StationCallsignValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"W1AW", "AA0ABC", "WRAB123", "KAB1234", "W1A", "VE3ABC", "EOC", "RED-CROSS-2"})
  void A34_AC7_callsignsWithAndWithoutALicenseAreAllowed(String callsign) {
    assertThat(StationCallsignValidator.isValid(callsign)).isTrue();
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "W1", "---", "w1aw", "W1 AW", "W1AW/4", "ABCDEFGHIJKLMNOPQRSTU"})
  void A34_AC7_everythingElseIsRefused(String callsign) {
    assertThat(StationCallsignValidator.isValid(callsign)).isFalse();
  }
}
