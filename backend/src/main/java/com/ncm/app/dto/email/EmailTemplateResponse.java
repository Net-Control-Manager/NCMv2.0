package com.ncm.app.dto.email;

import java.time.Instant;

public record EmailTemplateResponse(
    String templateKey,
    String description,
    String subjectTemplate,
    String htmlTemplate,
    String textTemplate,
    long version,
    Instant updatedAt) {}
