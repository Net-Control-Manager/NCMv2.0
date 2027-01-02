package com.ncm.app.dto.email;

import com.ncm.app.dto.PlainText;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/**
 * Filters for the admin portal's email log search. Every field is optional; {@code createdUntil} is
 * exclusive.
 *
 * @param recipient the whole address
 * @param text any part of a recipient, the subject or the template's key
 */
public record EmailLogSearchCriteria(
    @PlainText String recipient,
    @PlainText String status,
    @PlainText String templateKey,
    UUID bulkBatchId,
    Instant createdFrom,
    Instant createdUntil,
    @PlainText @Size(max = 254) String text) {

  /** Masked, because an Admin can search for anything, also for personal data. */
  @Override
  public String toString() {
    return "EmailLogSearchCriteria[****]";
  }
}
