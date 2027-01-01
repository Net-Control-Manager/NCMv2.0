package com.ncm.app.service.email;

import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ncm.IntegrationTest;
import com.ncm.TestEmailKeys;
import com.ncm.TestEmailLog;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.AccountEmailService;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.UserAccountService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * In this package because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class AccountEmailServiceIntegrationTest extends IntegrationTest {

  private static final String SITE = "https://ncm.example.com";

  private final String email = UUID.randomUUID() + "@example.com";
  private final AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());

  private final AccountEmailService service;
  private final OneUseLinkService oneUseLinkService;
  private final UserAccountService userAccountService;
  private final TestEmailLog testEmailLog;
  private final TestEmailKeys testEmailKeys;
  private final TransactionTemplate transactionTemplate;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  AccountEmailServiceIntegrationTest(
      AccountEmailService service,
      OneUseLinkService oneUseLinkService,
      UserAccountService userAccountService,
      TestEmailLog testEmailLog,
      TestEmailKeys testEmailKeys,
      TransactionTemplate transactionTemplate,
      JdbcTemplate jdbcTemplate) {
    this.service = service;
    this.oneUseLinkService = oneUseLinkService;
    this.userAccountService = userAccountService;
    this.testEmailLog = testEmailLog;
    this.testEmailKeys = testEmailKeys;
    this.transactionTemplate = transactionTemplate;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void setKeysAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @Test
  void AC19_theSignUpLinkIsHiddenInTheEmailLog(CapturedOutput log) {
    service.sendSignUpLink(email);

    assertLinkSentButHidden("sign-up-confirmation", SITE + "/signup/confirm", log);
  }

  /** The Kelvin sign becomes a normal k, so the address as typed may belong to someone else. */
  @Test
  void AC9_theLinkGoesToTheAddressThatTheAccountWillHave() {
    service.sendSignUpLink("\u212A" + email.toUpperCase());

    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient).send(any(), sent.capture());
    assertThat(sent.getValue().details().to()).containsExactly("k" + email);
  }

  @Test
  void AC19_thePasswordResetLinkIsHiddenInTheEmailLog(CapturedOutput log) {
    service.sendPasswordResetLink(user, email);

    assertLinkSentButHidden("password-reset", SITE + "/password-reset/confirm", log);
    assertThat(sentBody().textBody()).contains("your NCM User account");
  }

  @Test
  void aPasswordResetEmailSaysThatItIsForTheAdminAccount() {
    service.sendPasswordResetLink(new AccountName(AccountKind.ADMIN, UUID.randomUUID()), email);

    assertThat(sentBody().textBody()).contains("your NCM Admin account");
  }

  @Test
  void AC19_theEmailChangeLinkIsHiddenInTheEmailLog(CapturedOutput log) {
    service.sendEmailChangeLink(
        email, oneUseLinkService.createEmailChangeLink(user.toString(), email));

    assertLinkSentButHidden("email-change-confirmation", SITE + "/account/confirm-email", log);
  }

  @Test
  void AC19_theAdminInvitationLinkIsHiddenInTheEmailLog(CapturedOutput log) {
    service.sendAdminInvitation(new AccountName(AccountKind.ADMIN, UUID.randomUUID()), email);

    assertLinkSentButHidden("admin-invitation", SITE + "/admin/invitation", log);
  }

  @Test
  void AC19_theTwoFactorCodeIsHiddenInTheEmailLog(CapturedOutput log) {
    service.sendTwoFactorCode(email, new SecretValue("code-123456"));

    assertSentButHidden("two-factor-code", "code-123456", log);
  }

  @Test
  void AC19_anEmailIsRefusedBeforeTheTransactionCommits() {
    assertThatExceptionOfType(IllegalTransactionStateException.class)
        .isThrownBy(() ->
            transactionTemplate.executeWithoutResult(status -> service.sendSignUpLink(email)));
    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC8_someoneWithAnAccountIsToldToLogIn() {
    service.sendAccountExists(email);

    assertNoticeSent("sign-up-account-exists", SITE + "/login");
  }

  @Test
  void AC16_someoneWithADeletedAccountIsToldThatAnAdminCanRestoreIt() {
    service.sendAccountIsDeleted(email);

    assertNoticeSent("sign-up-account-deleted", "An NCM Admin can restore the account.");
  }

  @Test
  void AC15_theOldAddressIsToldAboutTheRequestedChange() {
    service.sendEmailChangeNotice(email);

    assertNoticeSent("email-change-notice", SITE + "/login");
  }

  @Test
  void AC15_anAddressThatHasAnAccountIsToldThatItCannotBeUsed() {
    service.sendEmailChangeAddressInUse(email);

    assertNoticeSent("email-change-address-in-use", "an NCM Admin can restore it");
  }

  @Test
  void AC16_theAddressIsToldAboutTheDeletion() {
    service.sendAccountDeletedNotice(email);

    assertNoticeSent("account-deleted-notice", "Its data is kept");
  }

  @Test
  void AC20_afterAFailedEmailTheAccountStaysAndANewLinkCanBeAskedFor() {
    AccountName account = userAccountService.createUser(email, "{test}hash", null);
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-2");

    assertThatExceptionOfType(ExternalServiceException.class)
        .isThrownBy(() -> service.sendPasswordResetLink(account, email));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM user_account WHERE id = ?", Integer.class, account.id()))
        .isEqualTo(1);
    service.sendPasswordResetLink(account, email);

    SecretValue token = new SecretValue(tokenIn(lastSentBody(2).textBody()));
    String holder =
        transactionTemplate.execute(
            status -> oneUseLinkService.useLink(LinkPurpose.PASSWORD_RESET, token).holder());
    assertThat(holder).isEqualTo(account.toString());
  }

  private void assertLinkSentButHidden(String templateKey, String page, CapturedOutput log) {
    String token = tokenIn(sentBody().textBody());
    assertThat(sentBody().htmlBody()).contains("href=\"" + page + "#" + token + "\"");
    assertThat(sentBody().textBody()).contains(page + "#" + token);
    assertSentButHidden(templateKey, token, log);
  }

  private void assertSentButHidden(String templateKey, String secret, CapturedOutput log) {
    EmailBody sent = sentBody();
    assertThat(sent.htmlBody()).contains(secret);
    assertThat(sent.textBody()).contains(secret);
    assertThat(sent.subject()).doesNotContain(secret);
    assertInLayout(sent);
    EmailLogResponse logged = loggedEmail();
    assertThat(logged.templateKey()).isEqualTo(templateKey);
    assertThat(logged.htmlBody()).contains("[hidden]").doesNotContain(secret);
    assertThat(logged.textBody()).contains("[hidden]").doesNotContain(secret);
    assertThat(logged.toString()).doesNotContain(secret);
    assertThat(log.getAll()).doesNotContain(secret);
  }

  private void assertNoticeSent(String templateKey, String expectedText) {
    EmailBody sent = sentBody();
    assertThat(sent.htmlBody()).contains(expectedText);
    assertThat(sent.textBody()).contains(expectedText);
    assertInLayout(sent);
    assertThat(loggedEmail().templateKey()).isEqualTo(templateKey);
  }

  private static void assertInLayout(EmailBody sent) {
    assertThat(sent.htmlBody())
        .startsWith("<!DOCTYPE html>")
        .contains("Net Control Manager\n</td>");
    assertThat(sent.textBody()).endsWith("--\nNet Control Manager\n");
  }

  private EmailBody sentBody() {
    return lastSentBody(1);
  }

  private EmailBody lastSentBody(int numberOfEmails) {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, times(numberOfEmails)).send(any(), sent.capture());
    assertThat(sent.getValue().details().to()).containsExactly(email);
    return sent.getValue().body();
  }

  private EmailLogResponse loggedEmail() {
    List<EmailLogSummaryResponse> logs =
        testEmailLog
            .searchEmailLogs(
                new EmailLogSearchCriteria(email, null, null, null, null, null, null),
                PageRequest.of(0, 10))
            .getContent();
    assertThat(logs).hasSize(1);
    return testEmailLog.getEmailLog(logs.getFirst().id());
  }
}
