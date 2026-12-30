package com.ncm.app.dto.email;

import java.time.Instant;
import java.util.List;

/**
 * An email template to edit.
 *
 * @param placeholders how to write each value that the template can show
 */
public record EmailTemplateResponse(
    String templateKey,
    String description,
    String subjectTemplate,
    String htmlTemplate,
    String textTemplate,
    List<String> placeholders,
    long version,
    Instant updatedAt) {}
