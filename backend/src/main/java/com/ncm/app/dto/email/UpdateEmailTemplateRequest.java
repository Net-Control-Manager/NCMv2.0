package com.ncm.app.dto.email;

/**
 * New subject, HTML and text for a template. {@code version} is the version the Admin edited, so a
 * change made by someone else in between is not overwritten.
 */
public record UpdateEmailTemplateRequest(
    String subjectTemplate, String htmlTemplate, String textTemplate, long version) {}
