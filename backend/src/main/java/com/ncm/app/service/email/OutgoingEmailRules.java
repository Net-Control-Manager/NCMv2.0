package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailAttachment;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.exception.BusinessRuleException;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** What must be true of an email before it is logged and sent (spec A1.3 §7). */
final class OutgoingEmailRules {

  static final String RECIPIENT_MISSING = "EMAIL_RECIPIENT_MISSING";
  static final String BODY_MISSING = "EMAIL_BODY_MISSING";
  static final String LINE_BREAK = "EMAIL_HEADER_LINE_BREAK";
  static final String ADDRESS_INVALID = "EMAIL_ADDRESS_INVALID";
  static final String ATTACHMENTS_TOO_LARGE = "EMAIL_ATTACHMENTS_TOO_LARGE";

  /**
   * SMTP2Go allows 50 MB for the whole email as sent. Base64 encoding makes files about 37% larger,
   * so 36 MB of files becomes about 49.3 MB and leaves room for the body and headers.
   */
  static final long MAX_ATTACHMENT_BYTES = 36_000_000;

  /** Not full email validation: only what keeps an entry from holding a second address. */
  private static final Pattern SINGLE_ADDRESS =
      Pattern.compile("[^\\s,;\"<>@]+@[^\\s,;\"<>@]+", Pattern.UNICODE_CHARACTER_CLASS);

  private OutgoingEmailRules() {}

  static void requireSendable(OutgoingEmail email) {
    requireRecipient(email.details());
    requireBody(email.body());
    requireSingleLineHeaders(email);
    requireSingleAddresses(email.details());
    requireAttachmentsWithinLimit(email.details().attachments());
  }

  private static void requireRecipient(EmailDetails details) {
    if (details.to().isEmpty()) {
      throw new BusinessRuleException(RECIPIENT_MISSING, "An email needs a To address.");
    }
  }

  private static void requireBody(EmailBody body) {
    if (body.htmlBody() == null && body.textBody() == null) {
      throw new BusinessRuleException(BODY_MISSING, "An email needs an HTML or text body.");
    }
  }

  /** A line break in a header value could add a header, such as a hidden recipient. */
  private static void requireSingleLineHeaders(OutgoingEmail email) {
    EmailDetails details = email.details();
    boolean hasLineBreak =
        Stream.of(
                Stream.of(email.sender(), email.body().subject(), details.replyTo()),
                details.to().stream(),
                details.cc().stream(),
                details.bcc().stream(),
                details.attachments().stream().map(EmailAttachment::fileName),
                details.attachments().stream().map(EmailAttachment::contentType))
            .flatMap(values -> values)
            .filter(Objects::nonNull)
            .anyMatch(value -> value.contains("\r") || value.contains("\n"));
    if (hasLineBreak) {
      throw new BusinessRuleException(
          LINE_BREAK, "Email addresses, subjects and file names can't contain line breaks.");
    }
  }

  /** If SMTP2Go split an entry, a second person would get the email. */
  private static void requireSingleAddresses(EmailDetails details) {
    boolean areAllSingle =
        Stream.of(details.to(), details.cc(), details.bcc())
            .flatMap(List::stream)
            .allMatch(entry -> SINGLE_ADDRESS.matcher(entry).matches());
    if (!areAllSingle) {
      throw new BusinessRuleException(
          ADDRESS_INVALID, "Each recipient must be exactly one email address, without a name.");
    }
  }

  /** Refuses oversized emails before anything is logged or sent (A1.3 AC16). */
  private static void requireAttachmentsWithinLimit(List<EmailAttachment> attachments) {
    long totalBytes =
        attachments.stream().mapToLong(attachment -> attachment.content().length).sum();
    if (totalBytes > MAX_ATTACHMENT_BYTES) {
      throw new BusinessRuleException(
          ATTACHMENTS_TOO_LARGE,
          "Attachments can't be larger than %d MB in total."
              .formatted(MAX_ATTACHMENT_BYTES / 1_000_000));
    }
  }
}
