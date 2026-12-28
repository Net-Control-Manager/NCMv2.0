package com.ncm.app.dto.email;

import java.util.List;
import java.util.UUID;

/** Everything about an email that is about to be sent, as it goes into the email log. */
public record PendingEmail(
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
    UUID bulkBatchId) {}
