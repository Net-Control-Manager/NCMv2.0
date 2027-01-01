package com.ncm.app.model.systemstatus;

import java.time.Instant;

/** One time that something went wrong, not stored yet. Never holds personal data. */
public record SystemErrorOccurrence(
    String kind, String subject, String detail, Instant happenedAt) {}
