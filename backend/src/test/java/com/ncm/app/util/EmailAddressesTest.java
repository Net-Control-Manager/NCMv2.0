package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmailAddressesTest {

  @Test
  void ignoresCapitalsAndSpacesAround() {
    assertThat(EmailAddresses.normalize(" Admin@Example.COM ")).isEqualTo("admin@example.com");
  }
}
