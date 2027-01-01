package com.ncm.app.dto.systemstatus;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/** A log line with its whole text. */
public record SystemLogResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant loggedAt,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) SystemLogLevel level,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String source,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String text) {}
