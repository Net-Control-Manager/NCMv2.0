package com.ncm.app.dto.email;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One row of the email log search results; the bodies are in {@link EmailLogResponse}. */
public record EmailLogSummaryResponse(
    UUID id,
    Instant createdAt,
    String status,
    String sender,
    List<String> toAddresses,
    String subject,
    String templateKey,
    UUID bulkBatchId) {}
