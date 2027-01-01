package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DefaultNetNameValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"Weekly Net", "", "{group} {groupcall} {type} {date} {freq}", "{date}{date}"})
  void A34_AC3_theFiveVariablesAreAllowed(String defaultNetName) {
    assertThat(DefaultNetNameValidator.isValid(defaultNetName)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{time}",
        "{Date}",
        "{ date }",
        "{}",
        "{date",
        "date}",
        "{{date}}",
        "{da{date}te}",
        "${date}}"
      })
  void A34_AC3_everyOtherBraceIsRefused(String defaultNetName) {
    assertThat(DefaultNetNameValidator.isValid(defaultNetName)).isFalse();
  }
}
