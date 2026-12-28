package com.ncm.app.dto.email;

import java.time.Instant;
import java.util.UUID;

/**
 * Filters for the admin portal's email log search. Every field is optional; {@code createdUntil} is
 * exclusive.
 */
public record EmailLogSearchCriteria(
    String recipient,
    String status,
    String templateKey,
    UUID bulkBatchId,
    Instant createdFrom,
    Instant createdUntil) {}
