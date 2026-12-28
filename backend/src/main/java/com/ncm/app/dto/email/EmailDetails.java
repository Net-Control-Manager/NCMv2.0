package com.ncm.app.dto.email;

import java.util.List;
import java.util.Objects;

/**
 * Who an email goes to and what is attached. Only {@code to} is required. Without {@code from}, the
 * email is sent from the {@code SMTP2GO_SENDER_ADDRESS} External Service Key.
 */
public record EmailDetails(
    List<String> to,
    List<String> cc,
    List<String> bcc,
    String from,
    String replyTo,
    List<EmailAttachment> attachments) {

  public EmailDetails {
    to = copyOrEmpty(to);
    cc = copyOrEmpty(cc);
    bcc = copyOrEmpty(bcc);
    attachments = copyOrEmpty(attachments);
  }

  private static <T> List<T> copyOrEmpty(List<T> values) {
    return List.copyOf(Objects.requireNonNullElse(values, List.of()));
  }
}
