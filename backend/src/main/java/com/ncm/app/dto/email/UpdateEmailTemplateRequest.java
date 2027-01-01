package com.ncm.app.dto.email;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * New subject, HTML and text for a template. {@code version} is the version the Admin edited, so a
 * change made by someone else in between is not overwritten.
 */
public record UpdateEmailTemplateRequest(
    @NotBlank @Size(max = 200) String subjectTemplate,
    @NotBlank @Size(max = 100_000) String htmlTemplate,
    @NotBlank @Size(max = 100_000) String textTemplate,
    long version) {}
