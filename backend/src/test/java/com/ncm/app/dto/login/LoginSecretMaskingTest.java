package com.ncm.app.dto.login;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class LoginSecretMaskingTest {

  @Test
  void AC21_theTextFormNeverShowsTheSecretOrTheCodes() {
    assertThat(new TotpSetupResponse("SECRET", "otpauth://SECRET").toString())
        .doesNotContain("SECRET");
    assertThat(new RecoveryCodesResponse(List.of("CODE")).toString()).doesNotContain("CODE");
    assertThat(
            new CompleteAdminSetupRequest(new SecretValue("SECRET"), "NAME", "NAME", "CODE")
                .toString())
        .doesNotContain("SECRET", "NAME")
        .doesNotContain("CODE");
  }
}
