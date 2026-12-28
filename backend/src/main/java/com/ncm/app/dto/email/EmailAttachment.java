package com.ncm.app.dto.email;

/** A file to send with an email. */
public record EmailAttachment(String fileName, String contentType, byte[] content) {}
