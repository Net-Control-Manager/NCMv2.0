package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/**
 * An email template to edit.
 *
 * @param placeholders how to write each value that the template can show
 */
public record EmailTemplateResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String templateKey,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subjectTemplate,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String htmlTemplate,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String textTemplate,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> placeholders,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}
