package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/** Whether a key is set and when it last changed. Never carries the value. */
public record ExternalServiceKeyStatusResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ExternalServiceKeyName name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isSet,
    Instant updatedAt) {}
