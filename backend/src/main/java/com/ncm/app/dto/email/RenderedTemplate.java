package com.ncm.app.dto.email;

/**
 * A template rendered twice: as it is sent, and as it goes into the email log, where every {@link
 * com.ncm.app.dto.SecretValue} is hidden.
 */
public record RenderedTemplate(EmailBody sentBody, EmailBody loggedBody) {}
