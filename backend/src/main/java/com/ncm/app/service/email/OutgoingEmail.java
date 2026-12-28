package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.dto.email.RenderedTemplate;
import java.util.UUID;

/**
 * A complete email: {@code body} is sent, {@code loggedBody} goes into the email log with codes and
 * links hidden. A basic email has no template key; a single one has no batch ID.
 */
record OutgoingEmail(
    String sender,
    EmailDetails details,
    EmailBody body,
    EmailBody loggedBody,
    String templateKey,
    UUID bulkBatchId) {

  static OutgoingEmail basic(String sender, EmailDetails details, EmailBody body) {
    return new OutgoingEmail(sender, details, body, body, null, null);
  }

  static OutgoingEmail ofTemplate(
      String sender, EmailDetails details, RenderedTemplate rendered, String templateKey) {
    return new OutgoingEmail(
        sender, details, rendered.sentBody(), rendered.loggedBody(), templateKey, null);
  }

  /** Whether it carries a code or link that the email log must not show (A1.3 AC18). */
  boolean hasHiddenValues() {
    return !body.equals(loggedBody);
  }

  OutgoingEmail inBatch(UUID batchId) {
    return new OutgoingEmail(sender, details, body, loggedBody, templateKey, batchId);
  }
}
