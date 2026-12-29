package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.TestSystemErrors;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.BulkEmailRecipient;
import com.ncm.app.dto.email.BulkEmailRequest;
import com.ncm.app.dto.email.BulkEmailResult;
import com.ncm.app.dto.email.EmailAttachment;
import com.ncm.app.dto.email.EmailAttachmentSummary;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(OutputCaptureExtension.class)
class EmailServiceIntegrationTest extends IntegrationTest {

  private static final String SENDER = "ncm@example.org";
  private static final SecretValue API_KEY = new SecretValue("api-test");
  private static final EmailBody TEXT = new EmailBody("Subject", null, "Hi");

  private final EmailService service;
  private final EmailLogService emailLogService;
  private final ExternalServiceKeyService externalServiceKeyService;
  private final PlatformTransactionManager transactionManager;
  private final TestLogin testLogin;
  private final TestSystemErrors testSystemErrors;
  private final String recipient = "test-" + UUID.randomUUID() + "@example.org";

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  EmailServiceIntegrationTest(
      EmailService service,
      EmailLogService emailLogService,
      ExternalServiceKeyService externalServiceKeyService,
      PlatformTransactionManager transactionManager,
      TestLogin testLogin,
      TestSystemErrors testSystemErrors) {
    this.service = service;
    this.emailLogService = emailLogService;
    this.externalServiceKeyService = externalServiceKeyService;
    this.transactionManager = transactionManager;
    this.testLogin = testLogin;
    this.testSystemErrors = testSystemErrors;
  }

  @BeforeEach
  void setKeysAndAcceptEmails() throws Exception {
    updateKey(ExternalServiceKeyName.SMTP2GO_SENDER_ADDRESS, new SecretValue(SENDER));
    updateKey(ExternalServiceKeyName.SMTP2GO_API_KEY, API_KEY);
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @Test
  void AC6_nextSendUsesTheUpdatedKeyWithoutRestart() throws Exception {
    service.sendEmailBasic(to(recipient), TEXT);
    SecretValue newKey = new SecretValue("api-new");
    updateKey(ExternalServiceKeyName.SMTP2GO_API_KEY, newKey);
    service.sendEmailBasic(to(recipient), TEXT);

    OutgoingEmail email = OutgoingEmail.basic(SENDER, to(recipient), TEXT);
    verify(smtp2GoClient).send(API_KEY, email);
    verify(smtp2GoClient).send(newKey, email);
  }

  @Test
  void AC12_sendsAndLogsAnHtmlEmailWithAnAttachment() {
    EmailDetails details =
        new EmailDetails(
            List.of(recipient),
            null,
            null,
            "net@example.org",
            "reply@example.org",
            List.of(new EmailAttachment("a.txt", "text/plain", new byte[5])));
    EmailBody body = new EmailBody("Subject", "<p>Hi</p>", null);

    UUID id = service.sendEmailBasic(details, body);

    verify(smtp2GoClient).send(API_KEY, OutgoingEmail.basic("net@example.org", details, body));
    EmailLogResponse logged = emailLogService.getEmailLog(id);
    assertThat(logged.status()).isEqualTo("SENT");
    assertThat(logged.providerEmailId()).isEqualTo("smtp2go-1");
    assertThat(logged.sender()).isEqualTo("net@example.org");
    assertThat(logged.replyTo()).isEqualTo("reply@example.org");
    assertThat(logged.htmlBody()).isEqualTo("<p>Hi</p>");
    assertThat(logged.attachments())
        .containsExactly(new EmailAttachmentSummary("a.txt", "text/plain", 5));
  }

  @Test
  void AC12_sendsPlainTextFromTheDefaultSender() {
    EmailLogResponse logged =
        emailLogService.getEmailLog(service.sendEmailBasic(to(recipient), TEXT));

    assertThat(logged.sender()).isEqualTo(SENDER);
    assertThat(logged.textBody()).isEqualTo("Hi");
    assertThat(logged.htmlBody()).isNull();
  }

  @Test
  void AC13_sendsARenderedTemplate() {
    UUID id =
        service.sendEmailTemplate(
            to(recipient), "test-greeting", Map.of("callsign", "K5ABC", "netName", "Skywarn"));

    EmailLogResponse logged = emailLogService.getEmailLog(id);
    assertThat(logged.templateKey()).isEqualTo("test-greeting");
    assertThat(logged.toAddresses()).containsExactly(recipient);
    assertThat(logged.htmlBody()).contains("<strong>K5ABC</strong>");
    assertThat(logged.textBody()).contains("K5ABC");
  }

  @Test
  void AC18_theRecipientGetsTheSecretButTheEmailLogAndSyslogDoNot(CapturedOutput log) {
    Map<String, ?> values =
        Map.of("callsign", new SecretValue("code-123456"), "netName", "Skywarn");

    UUID id = service.sendEmailTemplate(to(recipient), "test-greeting", values);

    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient).send(any(), sent.capture());
    assertThat(sent.getValue().body().subject()).contains("code-123456");
    assertThat(sent.getValue().body().htmlBody()).contains("code-123456");
    assertThat(sent.getValue().body().textBody()).contains("code-123456");
    EmailLogResponse logged = emailLogService.getEmailLog(id);
    assertThat(logged.toString()).doesNotContain("code-123456");
    assertThat(logged.textBody()).contains("[hidden]").contains("Skywarn");
    assertThat(log.getOut()).doesNotContain("code-123456");
  }

  @Test
  void AC18_bulkSendsHideSecretsInTheLogToo() {
    Map<String, ?> values =
        Map.of("callsign", new SecretValue("code-123456"), "netName", "Skywarn");

    service.sendBulkEmailTemplate(bulk(new BulkEmailRecipient(recipient, values)));

    assertThat(onlyLogFor(recipient).toString()).contains("[hidden]").doesNotContain("code-123456");
  }

  @Test
  void AC14_providerFailureIsLoggedAndRaisedWithoutTheProvidersText(CapturedOutput log) {
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 400: mailbox blocked"));

    assertThatThrownBy(() -> service.sendEmailBasic(to(recipient), TEXT))
        .isInstanceOfSatisfying(
            ExternalServiceException.class,
            exception -> assertThat(exception.getCode()).isEqualTo("EMAIL_NOT_SENT"))
        .hasMessageNotContaining("mailbox blocked")
        .hasNoCause();

    UUID id = logsFor(recipient).getFirst().id();
    // Spec A2.7 AC21, AC22: the Admins see it, without the address and the provider's text.
    assertThat(testSystemErrors.about("Email without a template"))
        .containsExactly("EMAIL_FAILED: SMTP2Go didn't accept it. Email log ID: " + id);
    EmailLogResponse logged = emailLogService.getEmailLog(id);
    assertThat(logged.status()).isEqualTo("FAILED");
    assertThat(logged.failureReason()).isEqualTo("HTTP 400: mailbox blocked");
    assertThat(log.getOut()).doesNotContain("mailbox blocked").doesNotContain(recipient);
  }

  @Test
  void AC14_refusesToSendInsideATransactionThatCouldEraseTheLog() {
    TransactionTemplate transaction = new TransactionTemplate(transactionManager);

    assertThatThrownBy(() ->
            transaction.executeWithoutResult(status -> service.sendEmailBasic(to(recipient), TEXT)))
        .isInstanceOf(IllegalTransactionStateException.class);
    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC15_sendsOneEmailPerRecipientWithASharedBatchId() {
    BulkEmailResult result =
        service.sendBulkEmailTemplate(
            bulk(bulkRecipient("a", "K5AAA"), bulkRecipient("b", "K5BBB")));

    assertThat(result.sentCount()).isEqualTo(2);
    assertThat(result.failedEmailLogIds()).isEmpty();
    EmailLogResponse first = onlyLogFor("a-" + recipient);
    EmailLogResponse second = onlyLogFor("b-" + recipient);
    assertThat(List.of(first.bulkBatchId(), second.bulkBatchId())).containsOnly(result.batchId());
    assertThat(first.toAddresses()).containsExactly("a-" + recipient);
    assertThat(first.ccAddresses()).isEmpty();
    assertThat(first.bccAddresses()).isEmpty();
    assertThat(first.textBody()).contains("K5AAA").doesNotContain("K5BBB");
    assertThat(second.textBody()).contains("K5BBB").doesNotContain("K5AAA");
  }

  @Test
  void AC15_continuesAfterAFailureAndReportsIt() {
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 400"))
        .thenReturn("smtp2go-2");

    BulkEmailResult result =
        service.sendBulkEmailTemplate(
            bulk(bulkRecipient("a", "K5AAA"), bulkRecipient("b", "K5BBB")));

    assertThat(result.sentCount()).isEqualTo(1);
    assertThat(result.failedEmailLogIds()).containsExactly(onlyLogFor("a-" + recipient).id());
    assertThat(onlyLogFor("a-" + recipient).status()).isEqualTo("FAILED");
    assertThat(onlyLogFor("b-" + recipient).status()).isEqualTo("SENT");
  }

  @Test
  void AC15_aMistakeForOneRecipientIsRefusedBeforeAnyoneIsSentAnything() {
    BulkEmailRequest request =
        bulk(
            bulkRecipient("a", "K5AAA"),
            new BulkEmailRecipient("b-" + recipient, Map.of("callsign", "K5BBB")));

    assertThatThrownBy(() -> service.sendBulkEmailTemplate(request))
        .isInstanceOf(BusinessRuleException.class);
    assertThat(logsFor("a-" + recipient)).isEmpty();
    verifyNoInteractions(smtp2GoClient);
  }

  private BulkEmailRecipient bulkRecipient(String prefix, String callsign) {
    return new BulkEmailRecipient(
        prefix + "-" + recipient, Map.of("callsign", callsign, "netName", "Skywarn"));
  }

  private static BulkEmailRequest bulk(BulkEmailRecipient... recipients) {
    return new BulkEmailRequest("test-greeting", null, null, null, List.of(recipients));
  }

  private EmailLogResponse onlyLogFor(String address) {
    List<EmailLogSummaryResponse> logs = logsFor(address);
    assertThat(logs).hasSize(1);
    return emailLogService.getEmailLog(logs.getFirst().id());
  }

  @Test
  void AC16_attachmentsOverTheLimitAreRefusedBeforeLoggingOrSending() {
    int half = (int) (OutgoingEmailRules.MAX_ATTACHMENT_BYTES / 2);
    EmailAttachment first = new EmailAttachment("a.bin", "application/pdf", new byte[half]);
    EmailAttachment second = new EmailAttachment("b.bin", "application/pdf", new byte[half + 1]);
    EmailDetails details =
        new EmailDetails(List.of(recipient), null, null, null, null, List.of(first, second));

    expectRefused(details, TEXT, "EMAIL_ATTACHMENTS_TOO_LARGE");
  }

  @Test
  void AC16_attachmentsAtTheLimitAreSent() {
    byte[] content = new byte[(int) OutgoingEmailRules.MAX_ATTACHMENT_BYTES];
    EmailDetails details =
        new EmailDetails(
            List.of(recipient),
            null,
            null,
            null,
            null,
            List.of(new EmailAttachment("a.bin", "application/pdf", content)));

    UUID id = service.sendEmailBasic(details, TEXT);

    assertThat(emailLogService.getEmailLog(id).status()).isEqualTo("SENT");
  }

  @Test
  void A27_AC22_anEmailThatNcmRefusesToSendIsRecorded() {
    testSystemErrors.deleteAll();

    assertThatThrownBy(() -> service.sendEmailBasic(to("not an address"), TEXT))
        .isInstanceOf(BusinessRuleException.class);

    assertThat(testSystemErrors.all())
        .singleElement()
        .asString()
        .startsWith("NCM couldn't send it: ")
        .doesNotContain("not an address");
  }

  @Test
  void refusesAnEmailWithoutARecipient() {
    expectRefused(
        new EmailDetails(null, List.of(recipient), null, null, null, null),
        TEXT,
        "EMAIL_RECIPIENT_MISSING");
  }

  @Test
  void refusesAnEmailWithoutABody() {
    expectRefused(to(recipient), new EmailBody("Subject", null, null), "EMAIL_BODY_MISSING");
  }

  @Test
  void refusesLineBreaksThatCouldAddMailHeaders() {
    expectRefused(
        to(recipient),
        new EmailBody("Subject\r\nBcc: victim@example.org", null, "Hi"),
        "EMAIL_HEADER_LINE_BREAK");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "%s,other@example.org",
        "%s, other@example.org",
        "%s;other@example.org",
        " ",
        "",
        "NCM <%s>",
        "\"%s\"",
        "@example.org",
        "operator@",
        "operator"
      })
  void refusesAnEntryThatIsNotExactlyOneAddress(String pattern) {
    List<String> entry = List.of(pattern.replace("%s", recipient));
    List<String> valid = List.of(recipient);

    expectAddressRefused(new EmailDetails(entry, null, null, null, null, null));
    expectAddressRefused(new EmailDetails(valid, entry, null, null, null, null));
    expectAddressRefused(new EmailDetails(valid, null, entry, null, null, null));
  }

  @Test
  void acceptsAnApostropheInAnAddressAndADisplayNameForTheSender() {
    EmailDetails details =
        new EmailDetails(
            List.of("o'brien-" + recipient),
            null,
            null,
            "NCM <ncm@example.org>",
            "Net Control <reply@example.org>",
            null);

    UUID id = service.sendEmailBasic(details, TEXT);

    assertThat(emailLogService.getEmailLog(id).status()).isEqualTo("SENT");
  }

  @Test
  void AC15_oneBadAddressRefusesTheBatchBeforeAnythingIsSent() {
    BulkEmailRequest request =
        bulk(bulkRecipient("a", "K5AAA"), bulkRecipient("b@example.org,b", "K5BBB"));

    assertThatThrownBy(() -> service.sendBulkEmailTemplate(request))
        .isInstanceOfSatisfying(
            BusinessRuleException.class,
            exception -> assertThat(exception.getCode()).isEqualTo("EMAIL_ADDRESS_INVALID"));
    assertThat(logsFor("a-" + recipient)).isEmpty();
    verifyNoInteractions(smtp2GoClient);
  }

  private void expectAddressRefused(EmailDetails details) {
    expectRefused(details, TEXT, "EMAIL_ADDRESS_INVALID");
    assertThatThrownBy(() -> service.sendEmailBasic(details, TEXT))
        .hasMessageNotContaining("example.org");
  }

  private void expectRefused(EmailDetails details, EmailBody body, String code) {
    assertThatThrownBy(() -> service.sendEmailBasic(details, body))
        .isInstanceOfSatisfying(
            BusinessRuleException.class,
            exception -> assertThat(exception.getCode()).isEqualTo(code));
    assertThat(logsFor(recipient)).isEmpty();
    verifyNoInteractions(smtp2GoClient);
  }

  private List<EmailLogSummaryResponse> logsFor(String address) {
    return emailLogService
        .searchEmailLogs(
            new EmailLogSearchCriteria(address, null, null, null, null, null),
            PageRequest.of(0, 10))
        .getContent();
  }

  /** Only the change needs an Admin: the emails in these tests are sent with nobody logged in. */
  private void updateKey(ExternalServiceKeyName name, SecretValue value) throws Exception {
    AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
    testLogin.runWithCode(admin, () -> externalServiceKeyService.updateKey(name, value));
  }

  private static EmailDetails to(String address) {
    return new EmailDetails(List.of(address), null, null, null, null, null);
  }
}
