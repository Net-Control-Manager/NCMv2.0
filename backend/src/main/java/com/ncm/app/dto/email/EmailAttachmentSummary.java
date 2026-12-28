package com.ncm.app.dto.email;

/** What was attached to an email: never the bytes. */
public record EmailAttachmentSummary(String fileName, String contentType, long sizeBytes) {}
