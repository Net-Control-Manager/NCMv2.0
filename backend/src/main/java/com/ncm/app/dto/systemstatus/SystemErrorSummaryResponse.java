package com.ncm.app.dto.systemstatus;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/** An error in the list. {@link SystemErrorKind} says what the subject is. */
public record SystemErrorSummaryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) SystemErrorKind kind,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subject,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int occurrences,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant lastAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isSolved) {}
