package com.ncm.app.dto.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LoginSecretMaskingTest {

  @Test
  void AC21_theTextFormNeverShowsTheSecretOrTheCodes() {
    assertThat(new TotpSetupResponse("SECRET", "otpauth://SECRET").toString())
        .doesNotContain("SECRET");
    assertThat(new RecoveryCodesResponse(List.of("CODE")).toString()).doesNotContain("CODE");
  }
}
