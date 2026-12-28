package com.ncm.app.dto.email;

import java.util.List;

/**
 * One template sent to many recipients, each with their own values. The attachments go to everyone.
 * Without {@code from}, the emails are sent from the {@code SMTP2GO_SENDER_ADDRESS} External
 * Service Key.
 */
public record BulkEmailRequest(
    String templateKey,
    String from,
    String replyTo,
    List<EmailAttachment> attachments,
    List<BulkEmailRecipient> recipients) {}
