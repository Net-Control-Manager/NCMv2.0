package com.ncm.app.dto.systemstatus;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * An error with everything about it.
 *
 * @param detail about the last time
 */
public record SystemErrorResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) SystemErrorKind kind,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subject,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String detail,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int occurrences,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant firstAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant lastAt) {}
