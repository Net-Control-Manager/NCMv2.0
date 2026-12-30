package com.ncm.app.dto.login;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.app.dto.ImpersonationResponse;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.AcceptAdminInvitationRequest;
import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.dto.account.AdminSetupResponse;
import com.ncm.app.dto.account.ChangeAdminRequest;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ChangePasswordRequest;
import com.ncm.app.dto.account.ChangePhoneNumberRequest;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import com.ncm.app.dto.account.CompletePasswordResetRequest;
import com.ncm.app.dto.account.CompleteSignUpRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.dto.account.InviteAdminRequest;
import com.ncm.app.dto.account.PasswordResetLinkRequest;
import com.ncm.app.dto.account.SignUpRequest;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import java.util.List;
import java.util.UUID;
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
  void AC21_theTextFormOfAnAccountChangeShowsNoPersonalDataOrSecret() {
    assertThat(new AccountResponse("EMAIL", "PHONE", true).toString())
        .doesNotContain("EMAIL", "PHONE");
    assertThat(new ChangeEmailRequest("EMAIL").toString()).doesNotContain("EMAIL");
    assertThat(new ChangePhoneNumberRequest("PHONE").toString()).doesNotContain("PHONE");
    assertThat(new ChangePasswordRequest(new SecretValue("SECRET")).toString())
        .doesNotContain("SECRET");
    assertThat(new ConfirmEmailChangeRequest(new SecretValue("TOKEN")).toString())
        .doesNotContain("TOKEN");
  }

  @Test
  void AC21_theTextFormOfAPasswordResetShowsNoPersonalDataOrSecret() {
    assertThat(new PasswordResetLinkRequest("EMAIL").toString()).doesNotContain("EMAIL");
    assertThat(
            new CompletePasswordResetRequest(new SecretValue("TOKEN"), new SecretValue("SECRET"))
                .toString())
        .doesNotContain("TOKEN", "SECRET");
  }

  @Test
  void requestsAndAnswersAboutOtherAccountsHidePersonalData() {
    UUID id = UUID.randomUUID();

    assertThat(
            List.of(
                    new AdminResponse(id, "EMAIL", "NAME", "NAME", "PHONE", true, false),
                    new UserResponse(id, "EMAIL", "PHONE", false, false, false, false, List.of()),
                    new UserSearchRequest("EMAIL", null),
                    new ImpersonationResponse("EMAIL", 1),
                    new InviteAdminRequest("EMAIL"),
                    new ChangeAdminRequest("NAME", "NAME", "PHONE"),
                    new AcceptAdminInvitationRequest(
                        new SecretValue("TOKEN"), new SecretValue("SECRET")),
                    new AdminSetupResponse("SECRET", "otpauth://SECRET", true))
                .toString())
        .doesNotContain("EMAIL", "NAME", "PHONE", "TOKEN", "SECRET");
  }
}
