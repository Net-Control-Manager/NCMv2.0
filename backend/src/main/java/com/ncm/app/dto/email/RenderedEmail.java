package com.ncm.app.dto.email;

/** A template rendered with its values and wrapped in the layout, ready to send or preview. */
public record RenderedEmail(String subject, String htmlBody, String textBody) {}
