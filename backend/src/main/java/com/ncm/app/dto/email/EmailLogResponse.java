package com.ncm.app.dto.email;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Everything logged about one email (spec A1.3 deliverable 2). */
public record EmailLogResponse(
    UUID id,
    Instant createdAt,
    String status,
    Instant statusChangedAt,
    String sender,
    List<String> toAddresses,
    List<String> ccAddresses,
    List<String> bccAddresses,
    String replyTo,
    String subject,
    String htmlBody,
    String textBody,
    String templateKey,
    List<EmailAttachmentSummary> attachments,
    String providerEmailId,
    String failureReason,
    UUID bulkBatchId) {}
