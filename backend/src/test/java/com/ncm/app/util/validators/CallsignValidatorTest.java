package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CallsignValidatorTest {

  @ParameterizedTest
  @ValueSource(strings = {"W1AW", "K0ABC", "N5XYZ", "AA1A", "AL7ABC", "KA0A", "WB9XYZ", "KD0ABC"})
  void AC1_acceptsAmateurCallsigns(String callsign) {
    assertThat(CallsignValidator.isAmateur(callsign)).isTrue();
    assertThat(CallsignValidator.isGmrs(callsign)).isFalse();
    assertThat(CallsignValidator.isValid(callsign)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"WRAB123", "WSKQ999", "KAA1234", "WAB0001"})
  void AC1_acceptsGmrsCallsigns(String callsign) {
    assertThat(CallsignValidator.isGmrs(callsign)).isTrue();
    assertThat(CallsignValidator.isAmateur(callsign)).isFalse();
    assertThat(CallsignValidator.isValid(callsign)).isTrue();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "w1aw",
        "wrab123",
        " W1AW",
        "W1AW ",
        "W1 AW",
        "W1AW\n",
        "WRAB 123",
        // A special-event 1x1 callsign.
        "K1A",
        // The FCC gives out neither this prefix nor this length.
        "AM1A",
        "KD0ABCD",
        "K1AW/M",
        "NRAB123",
        "KRAB123",
        "WRAB12",
        // Looks like W1AW, but the 1 is an Arabic digit.
        "W\u0661AW",
        // Custom callsigns of unlicensed Stations are not FCC callsigns (AC2).
        "EMCOMM",
        "CAPT1"
      })
  void AC1_AC2_refusesEverythingElse(String callsign) {
    assertThat(CallsignValidator.isAmateur(callsign)).isFalse();
    assertThat(CallsignValidator.isGmrs(callsign)).isFalse();
    assertThat(CallsignValidator.isValid(callsign)).isFalse();
  }
}
