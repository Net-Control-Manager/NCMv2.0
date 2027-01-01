package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/** An email template in the list of the admin portal (spec A2.7 AC25). */
public record EmailTemplateSummaryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String templateKey,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subjectTemplate,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}
