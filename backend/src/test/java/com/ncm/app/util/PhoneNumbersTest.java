package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PhoneNumbersTest {

  @ParameterizedTest
  @CsvSource({
    "4025550100, +1 402-555-0100",
    "(402) 555-0100, +1 402-555-0100",
    "1-402-555-0100, +1 402-555-0100",
    "+1 402 555 0100, +1 402-555-0100",
    "402-555-0100 x12, +1 402-555-0100 ext. 12",
    "+44 20 7946 0018, +44 20 7946 0018",
    "+4930901820, +49 30 901820",
  })
  void A24_AC4_writesTheInternationalFormWithTheExtension(String typed, String saved) {
    assertThat(PhoneNumbers.normalize(typed)).isEqualTo(saved);
    assertThat(PhoneNumbers.normalize(saved)).isEqualTo(saved);
  }

  @Test
  void A24_AC4_noNumberStaysNoNumber() {
    assertThat(PhoneNumbers.normalize(null)).isNull();
  }

  @Test
  void neverQuotesWhatIsNotANumber() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> PhoneNumbers.normalize("call me"))
        .withMessage("Not a phone number")
        .withNoCause();
  }
}
