package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TemporaryCallsignValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "EMCOMM",
        "CAPT1",
        "EOC",
        "911",
        "RED-CROSS-2",
        "ABCDEFGHIJKLMNOPQRST",
        "W1AWESOME"
      })
  void AC18_anyOtherCallsignIsAllowed(String callsign) {
    assertThat(TemporaryCallsignValidator.isValid(callsign)).isTrue();
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(
      strings = {
        "",
        "AB",
        "ABCDEFGHIJKLMNOPQRSTU",
        "emcomm",
        "RED CROSS",
        "CAPT_1",
        "ÄBC",
        "EOC\n"
      })
  void AC18_aWrongFormIsRefused(String callsign) {
    assertThat(TemporaryCallsignValidator.isValid(callsign)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"---", "--------------------"})
  void AC18_onlyHyphensAreRefused(String callsign) {
    assertThat(TemporaryCallsignValidator.isValid(callsign)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"--A", "-1-"})
  void AC18_oneLetterOrDigitIsEnough(String callsign) {
    assertThat(TemporaryCallsignValidator.isValid(callsign)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"W1AW", "KA1ABC", "WRAA001", "KAA1234", "W1AW-EOC", "EOC-W1AW", "A-WRAA001-B"})
  void AC18_theFormOfAnFccCallsignIsRefusedAlsoAsAPart(String callsign) {
    assertThat(TemporaryCallsignValidator.isValid(callsign)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"W1-AW", "W-1-A-W", "WRAA-001", "-W1AW-"})
  void AC18_theFormOfAnFccCallsignIsRefusedAlsoWithHyphensInIt(String callsign) {
    assertThat(TemporaryCallsignValidator.isValid(callsign)).isFalse();
  }
}
