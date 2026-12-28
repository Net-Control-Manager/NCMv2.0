package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.app.config.EmailLogSettings;
import com.ncm.app.dao.email.EmailLogRepository;
import com.ncm.app.dto.email.EmailAttachmentSummary;
import com.ncm.app.dto.email.PendingEmail;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class EmailLogRetentionIntegrationTest extends IntegrationTest {

  private final EmailLogService service;
  private final EmailLogRepository repository;
  private final EmailLogMapper mapper;
  private final JdbcClient jdbc;
  private final TransactionTemplate transaction;

  @Autowired
  EmailLogRetentionIntegrationTest(
      EmailLogService service,
      EmailLogRepository repository,
      EmailLogMapper mapper,
      JdbcClient jdbc,
      PlatformTransactionManager transactionManager) {
    this.service = service;
    this.repository = repository;
    this.mapper = mapper;
    this.jdbc = jdbc;
    this.transaction = new TransactionTemplate(transactionManager);
  }

  @Test
  void AC17_byDefaultLogsAreKeptForever() {
    UUID veryOld = logFromDaysAgo(10_000);

    service.deleteExpiredEmailLogs();

    assertThat(repository.existsById(veryOld)).isTrue();
  }

  @Test
  void AC17_withARetentionOnlyOlderLogsAndTheirAttachmentsAreDeleted() {
    UUID expired = logFromDaysAgo(31);
    UUID recent = logFromDaysAgo(29);
    EmailLogService keeps30Days = new EmailLogService(repository, mapper, new EmailLogSettings(30));

    transaction.executeWithoutResult(status -> keeps30Days.deleteExpiredEmailLogs());

    assertThat(repository.existsById(expired)).isFalse();
    assertThat(attachmentRows(expired)).isZero();
    assertThat(repository.existsById(recent)).isTrue();
    assertThat(attachmentRows(recent)).isEqualTo(1);
  }

  @Test
  void AC17_aNegativeRetentionIsRefused() {
    assertThatThrownBy(() -> new EmailLogSettings(-1)).isInstanceOf(IllegalArgumentException.class);
  }

  private UUID logFromDaysAgo(int days) {
    UUID id =
        service.recordPending(
            new PendingEmail(
                "ncm@example.org",
                List.of("operator@example.org"),
                List.of(),
                List.of(),
                null,
                "Subject",
                null,
                "Hi",
                null,
                List.of(new EmailAttachmentSummary("a.txt", "text/plain", 1)),
                null));
    jdbc.sql("UPDATE ncm.email_log SET created_at = now() - make_interval(days => ?) WHERE id = ?")
        .param(days)
        .param(id)
        .update();
    return id;
  }

  private long attachmentRows(UUID emailLogId) {
    return jdbc.sql("SELECT count(*) FROM ncm.email_log_attachment WHERE email_log_id = ?")
        .param(emailLogId)
        .query(Long.class)
        .single();
  }
}
