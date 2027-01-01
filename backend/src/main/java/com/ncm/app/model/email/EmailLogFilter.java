package com.ncm.app.model.email;

import java.time.Instant;
import java.util.UUID;

/** Optional filters for searching the email log; a null field means "any". */
public record EmailLogFilter(
    String recipient,
    String status,
    String templateKey,
    UUID bulkBatchId,
    Instant createdFrom,
    Instant createdUntil,
    String text) {}
