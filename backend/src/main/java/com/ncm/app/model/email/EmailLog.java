package com.ncm.app.model.email;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One email the app sent or tried to send (spec A1.3 deliverable 2). A log starts {@code PENDING}
 * and ends {@code SENT} or {@code FAILED}, once.
 */
@Entity
@Table(name = "email_log")
@Getter
@Setter
public class EmailLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private Instant createdAt;

  @Enumerated(EnumType.STRING)
  private EmailLogStatus status;

  private Instant statusChangedAt;
  private String sender;

  @JdbcTypeCode(SqlTypes.ARRAY)
  private List<String> toAddresses = new ArrayList<>();

  @JdbcTypeCode(SqlTypes.ARRAY)
  private List<String> ccAddresses = new ArrayList<>();

  @JdbcTypeCode(SqlTypes.ARRAY)
  private List<String> bccAddresses = new ArrayList<>();

  private String replyTo;
  private String subject;
  private String htmlBody;
  private String textBody;
  private String templateKey;
  private String providerEmailId;
  private String failureReason;
  private UUID bulkBatchId;

  @ElementCollection
  @CollectionTable(name = "email_log_attachment", joinColumns = @JoinColumn(name = "email_log_id"))
  private List<EmailLogAttachment> attachments = new ArrayList<>();

  public void markPending(Instant now) {
    status = EmailLogStatus.PENDING;
    createdAt = now;
    statusChangedAt = now;
  }

  public void markSent(String sentProviderEmailId, Instant now) {
    requirePending();
    status = EmailLogStatus.SENT;
    providerEmailId = sentProviderEmailId;
    statusChangedAt = now;
  }

  public void markFailed(String reason, Instant now) {
    requirePending();
    status = EmailLogStatus.FAILED;
    failureReason = reason;
    statusChangedAt = now;
  }

  private void requirePending() {
    if (status != EmailLogStatus.PENDING) {
      throw new IllegalStateException("Email " + id + " is already " + status);
    }
  }
}
