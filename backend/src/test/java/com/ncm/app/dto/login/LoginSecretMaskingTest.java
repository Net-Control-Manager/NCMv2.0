package com.ncm.app.dto.login;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import com.ncm.app.dto.account.CompletePasswordResetRequest;
import com.ncm.app.dto.account.CompleteSignUpRequest;
import com.ncm.app.dto.account.PasswordResetLinkRequest;
import com.ncm.app.dto.account.SignUpRequest;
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

  @Test
  void AC21_theTextFormOfASignUpShowsNoPersonalData() {
    assertThat(new SignUpRequest("EMAIL").toString()).doesNotContain("EMAIL");
    assertThat(
            new CompleteSignUpRequest(new SecretValue("TOKEN"), new SecretValue("SECRET"), "PHONE")
                .toString())
        .doesNotContain("TOKEN", "SECRET")
        .doesNotContain("PHONE");
  }

  @Test
  void AC21_theTextFormOfAPasswordResetShowsNoPersonalDataOrSecret() {
    assertThat(new PasswordResetLinkRequest("EMAIL").toString()).doesNotContain("EMAIL");
    assertThat(
            new CompletePasswordResetRequest(new SecretValue("TOKEN"), new SecretValue("SECRET"))
                .toString())
        .doesNotContain("TOKEN", "SECRET");
  }
}
