package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;

/** What was attached to an email: never the bytes. */
public record EmailAttachmentSummary(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fileName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String contentType,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long sizeBytes) {}
