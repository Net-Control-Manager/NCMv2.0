package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Everything logged about one email (spec A1.3 deliverable 2). */
public record EmailLogResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String status,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant statusChangedAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String sender,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> toAddresses,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> ccAddresses,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> bccAddresses,
    String replyTo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subject,
    String htmlBody,
    String textBody,
    String templateKey,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<EmailAttachmentSummary> attachments,
    String providerEmailId,
    String failureReason,
    UUID bulkBatchId) {}
