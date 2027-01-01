package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record EmailLayoutResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String htmlLayout,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String textLayout,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}
