package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CallsignsTest {

  @Test
  void ignoresSmallLettersAndSpacesAround() {
    assertThat(Callsigns.normalize(" w1aw ")).isEqualTo("W1AW");
  }
}
