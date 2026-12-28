package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailAttachment;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

/**
 * Sends one real email with an attachment through SMTP2Go. Runs only when asked: set the three
 * {@code NCM_REAL_EMAIL_} variables in the shell, never in a file, and run {@code ./mvnw -pl
 * backend test -Dtest=RealEmailTest}. The API key is stored only in the test's own database, which
 * is deleted afterwards. Whether the attachment arrived intact can only be seen in the inbox.
 */
@EnabledIfEnvironmentVariable(named = "NCM_REAL_EMAIL_API_KEY", matches = ".+")
@EnabledIfEnvironmentVariable(named = "NCM_REAL_EMAIL_SENDER", matches = ".+")
@EnabledIfEnvironmentVariable(named = "NCM_REAL_EMAIL_RECIPIENT", matches = ".+")
class RealEmailTest extends IntegrationTest {

  private static final EmailAttachment ATTACHMENT =
      new EmailAttachment(
          "ncm-test.txt",
          "text/plain; charset=utf-8",
          "This attachment arrived intact: é ✓ 73".getBytes(StandardCharsets.UTF_8));

  private final EmailService emailService;
  private final EmailLogService emailLogService;
  private final ExternalServiceKeyService externalServiceKeyService;
  private final TestLogin testLogin;

  @Autowired
  RealEmailTest(
      EmailService emailService,
      EmailLogService emailLogService,
      ExternalServiceKeyService externalServiceKeyService,
      TestLogin testLogin) {
    this.emailService = emailService;
    this.emailLogService = emailLogService;
    this.externalServiceKeyService = externalServiceKeyService;
    this.testLogin = testLogin;
  }

  @Test
  void smtp2GoAcceptsARealEmailWithAnAttachment() throws Exception {
    setKey(ExternalServiceKeyName.SMTP2GO_API_KEY, "NCM_REAL_EMAIL_API_KEY");
    setKey(ExternalServiceKeyName.SMTP2GO_SENDER_ADDRESS, "NCM_REAL_EMAIL_SENDER");
    String recipient = System.getenv("NCM_REAL_EMAIL_RECIPIENT");

    send(recipient);

    EmailLogResponse logged = onlyLogFor(recipient);
    assertThat(logged.failureReason()).as("SMTP2Go's reason for refusing the email").isNull();
    assertThat(logged.status()).isEqualTo("SENT");
  }

  private void setKey(ExternalServiceKeyName name, String variable) throws Exception {
    SecretValue value = new SecretValue(System.getenv(variable));
    AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
    testLogin.runWithCode(admin, () -> externalServiceKeyService.updateKey(name, value));
  }

  private void send(String recipient) {
    EmailDetails details =
        new EmailDetails(List.of(recipient), null, null, null, null, List.of(ATTACHMENT));
    EmailBody body =
        new EmailBody(
            "NCM test email",
            "<p>This is a test email from NCM. It has one attachment.</p>",
            "This is a test email from NCM. It has one attachment.");
    try {
      emailService.sendEmailBasic(details, body);
    } catch (ExternalServiceException exception) {
      // Says only that it failed. The email log, checked next, says why.
      assertThat(exception.getCode()).isEqualTo(EmailService.NOT_SENT);
    }
  }

  private EmailLogResponse onlyLogFor(String recipient) {
    EmailLogSearchCriteria criteria =
        new EmailLogSearchCriteria(recipient, null, null, null, null, null);
    UUID id =
        emailLogService
            .searchEmailLogs(criteria, PageRequest.of(0, 1))
            .getContent()
            .getFirst()
            .id();
    return emailLogService.getEmailLog(id);
  }
}
