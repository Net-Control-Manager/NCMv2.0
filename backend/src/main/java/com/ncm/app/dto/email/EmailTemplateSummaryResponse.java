package com.ncm.app.dto.email;

import java.time.Instant;

/** An email template in the list of the admin portal (spec A2.7 AC25). */
public record EmailTemplateSummaryResponse(
    String templateKey, String description, String subjectTemplate, Instant updatedAt) {}
