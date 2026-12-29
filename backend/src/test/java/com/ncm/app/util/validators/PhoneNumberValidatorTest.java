package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumberValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "4025550100",
        "(402) 555-0100",
        "+1 402.555.0100",
        "+1 402-555-0100 ext. 12",
        "+44 20 7946 0018",
        "+49 30 901820",
        "+81 3-1234-5678",
        "+61 2 5550 1234",
      })
  void A24_AC3_acceptsValidNumbersFromAnyCountry(String phoneNumber) {
    assertThat(PhoneNumberValidator.isValid(phoneNumber)).isTrue();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "call me",
        "call me at 402-555-0100",
        "12",
        "555-0100",
        // The area code 555 doesn't exist.
        "+1 555 123 4567",
        // A London number without its country code isn't a US number.
        "020 7946 0018",
        "+999 402 555 0100",
        "4025550100 4025550100 4025550100",
      })
  void A24_AC3_refusesAnythingElse(String phoneNumber) {
    assertThat(PhoneNumberValidator.isValid(phoneNumber)).isFalse();
  }

  @Test
  void A24_AC3_refusesVeryLongTextQuickly() {
    assertThat(PhoneNumberValidator.isValid("4".repeat(100_000))).isFalse();
  }
}
