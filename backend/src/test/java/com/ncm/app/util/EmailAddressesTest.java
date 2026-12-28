package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EmailAddressesTest {

  @Test
  void ignoresCapitalsAndSpacesAround() {
    assertThat(EmailAddresses.normalize(" Admin@Example.COM ")).isEqualTo("admin@example.com");
  }

  /** In order: capitals, a separate accent, wide letters, the encoded domain, a wide dot. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        " JOS\u00c9@B\u00dcCHER.example ",
        "jose\u0301@bu\u0308cher.example",
        "\uff4a\uff4f\uff53\u00e9@\uff42\u00fccher.example",
        "jos\u00e9@xn--bcher-kva.example",
        "jos\u00e9@b\u00fccher\u3002example"
      })
  void AC25_unifiesEveryWayToWriteAnAddress(String address) {
    assertThat(EmailAddresses.unifySpelling(address))
        .isEqualTo(EmailAddresses.unifySpelling("jos\u00e9@b\u00fccher.example"));
  }

  @Test
  void AC25_keepsDifferentAddressesApart() {
    assertThat(EmailAddresses.unifySpelling("jos\u00e9@example.com"))
        .isNotEqualTo(EmailAddresses.unifySpelling("jose@example.com"));
  }
}
