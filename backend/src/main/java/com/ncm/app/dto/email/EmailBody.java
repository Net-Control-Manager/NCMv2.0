package com.ncm.app.dto.email;

/** The subject and content of an email. An email needs an HTML body, a plain-text body, or both. */
public record EmailBody(String subject, String htmlBody, String textBody) {}
