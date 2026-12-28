package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.app.dto.email.EmailAttachmentSummary;
import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.dto.email.PendingEmail;
import com.ncm.app.exception.BusinessRuleException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@ExtendWith(OutputCaptureExtension.class)
class EmailLogServiceIntegrationTest extends IntegrationTest {

  private static final String RECIPIENT = "operator@example.org";
  private static final String SUBJECT = "Net reminder for K5ABC";

  private final EmailLogService service;

  @Autowired
  EmailLogServiceIntegrationTest(EmailLogService service) {
    this.service = service;
  }

  @Test
  void AC10_logsEveryDetailOfTheEmail() {
    UUID batch = UUID.randomUUID();
    PendingEmail pending =
        new PendingEmail(
            "ncm@example.org",
            List.of(RECIPIENT),
            List.of("cc@example.org"),
            List.of("bcc@example.org"),
            "reply@example.org",
            SUBJECT,
            "<p>Hi</p>",
            "Hi",
            "test-greeting",
            List.of(new EmailAttachmentSummary("roster.pdf", "application/pdf", 1234)),
            batch);

    UUID id = service.recordPending(pending);
    service.markSent(id, "smtp2go-123");

    EmailLogResponse logged = service.getEmailLog(id);
    assertThat(logged)
        .usingRecursiveComparison()
        .comparingOnlyFields(
            "sender",
            "toAddresses",
            "ccAddresses",
            "bccAddresses",
            "replyTo",
            "subject",
            "htmlBody",
            "textBody",
            "templateKey",
            "attachments",
            "bulkBatchId")
        .isEqualTo(pending);
    assertThat(logged.status()).isEqualTo("SENT");
    assertThat(logged.providerEmailId()).isEqualTo("smtp2go-123");
    assertThat(logged.statusChangedAt()).isAfterOrEqualTo(logged.createdAt());
  }

  @Test
  void AC10_syslogCarriesTheIdButNoPersonalData(CapturedOutput log) {
    UUID id = service.recordPending(pending(RECIPIENT, "test-syslog", null));
    service.markFailed(id, "SMTP2Go returned HTTP 401 for " + RECIPIENT);

    assertThat(log.getOut())
        .contains("Email " + id + " recorded as PENDING")
        .contains("Email " + id + " FAILED")
        .doesNotContain(RECIPIENT)
        .doesNotContain(SUBJECT)
        .doesNotContain("HTTP 401");
    assertThat(service.getEmailLog(id).failureReason()).contains("HTTP 401");
  }

  @Test
  void AC10_anEmailIsFinishedOnlyOnce() {
    UUID id = service.recordPending(pending(RECIPIENT, "test-once", null));
    service.markSent(id, "smtp2go-1");

    assertThatThrownBy(() -> service.markFailed(id, "late failure"))
        .isInstanceOf(IllegalStateException.class);
    assertThat(service.getEmailLog(id).status()).isEqualTo("SENT");
  }

  @Test
  void AC11_findsByRecipientIgnoringCaseAcrossToCcAndBcc() {
    String key = "test-" + UUID.randomUUID();
    UUID byTo = service.recordPending(pending("Station@Example.org", key, null));
    UUID other = service.recordPending(pending("other@example.org", key, null));

    assertThat(ids(search("station@example.org", null, key, null, null))).containsExactly(byTo);
    assertThat(ids(search("bcc@example.org", null, key, null, null)))
        .containsExactlyInAnyOrder(byTo, other);
  }

  @Test
  void AC11_filtersByStatusTemplateBatchAndTime() {
    String key = "test-" + UUID.randomUUID();
    UUID batch = UUID.randomUUID();
    Instant before = Instant.now();
    UUID sent = service.recordPending(pending(RECIPIENT, key, batch));
    service.markSent(sent, "smtp2go-2");
    UUID pendingOnly = service.recordPending(pending(RECIPIENT, key, null));

    assertThat(ids(search(null, "SENT", key, null, null))).containsExactly(sent);
    assertThat(ids(search(null, null, null, batch, null))).containsExactly(sent);
    assertThat(ids(search(null, null, key, null, before))).containsExactly(pendingOnly, sent);
    assertThat(ids(search(null, null, key, null, Instant.now().plusSeconds(60)))).isEmpty();
  }

  @Test
  void AC11_pagesNewestFirst() {
    String key = "test-" + UUID.randomUUID();
    UUID first = service.recordPending(pending(RECIPIENT, key, null));
    UUID second = service.recordPending(pending(RECIPIENT, key, null));
    EmailLogSearchCriteria criteria = new EmailLogSearchCriteria(null, null, key, null, null, null);

    Page<EmailLogSummaryResponse> page = service.searchEmailLogs(criteria, PageRequest.of(0, 1));

    assertThat(page.getTotalElements()).isEqualTo(2);
    assertThat(ids(page.getContent())).containsExactly(second);
    assertThat(ids(service.searchEmailLogs(criteria, PageRequest.of(1, 1)).getContent()))
        .containsExactly(first);
  }

  @Test
  void AC11_unknownStatusIsRefused() {
    EmailLogSearchCriteria criteria =
        new EmailLogSearchCriteria(null, "LOST", null, null, null, null);

    assertThatThrownBy(() -> service.searchEmailLogs(criteria, PageRequest.of(0, 10)))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EMAIL_LOG_STATUS_UNKNOWN");
  }

  private List<EmailLogSummaryResponse> search(
      String recipient, String status, String key, UUID batch, Instant from) {
    return service
        .searchEmailLogs(
            new EmailLogSearchCriteria(recipient, status, key, batch, from, null),
            PageRequest.of(0, 50))
        .getContent();
  }

  private static List<UUID> ids(List<EmailLogSummaryResponse> logs) {
    return logs.stream().map(EmailLogSummaryResponse::id).toList();
  }

  private static PendingEmail pending(String to, String templateKey, UUID batch) {
    return new PendingEmail(
        "ncm@example.org",
        List.of(to),
        List.of(),
        List.of("bcc@example.org"),
        null,
        SUBJECT,
        "<p>Body</p>",
        "Body",
        templateKey,
        List.of(),
        batch);
  }
}
