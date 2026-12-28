package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class Base32Test {

  /** The published test value of RFC 4648. */
  @Test
  void encodesBytes() {
    assertThat(Base32.encode("fooba".getBytes(StandardCharsets.US_ASCII))).isEqualTo("MZXW6YTB");
  }

  @Test
  void keepsLeadingZeros() {
    assertThat(Base32.encode(new byte[] {0, 0, 0, 0, 1})).isEqualTo("AAAAAAAB");
  }

  @Test
  void refusesALengthThatNeedsPadding() {
    assertThatIllegalArgumentException().isThrownBy(() -> Base32.encode(new byte[4]));
  }
}
