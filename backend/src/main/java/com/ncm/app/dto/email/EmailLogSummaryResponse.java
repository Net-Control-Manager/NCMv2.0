package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One row of the email log search results; the bodies are in {@link EmailLogResponse}. */
public record EmailLogSummaryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String status,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String sender,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> toAddresses,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subject,
    String templateKey,
    UUID bulkBatchId) {}
