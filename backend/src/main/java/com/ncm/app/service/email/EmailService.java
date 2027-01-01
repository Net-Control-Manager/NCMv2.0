package com.ncm.app.service.email;

import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.BulkEmailRecipient;
import com.ncm.app.dto.email.BulkEmailRequest;
import com.ncm.app.dto.email.BulkEmailResult;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.dto.email.RenderedTemplate;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sends every email the app sends, and logs each one (spec A1.3 §3.3).
 *
 * <p>Refuses to run inside a transaction. The call to SMTP2Go can be slow and must not hold a
 * database connection, and a caller's rollback would erase the email log. Callers send after their
 * own transaction has committed.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.NEVER)
public class EmailService {

  public static final String NOT_SENT = "EMAIL_NOT_SENT";

  private final ExternalServiceKeyService externalServiceKeyService;
  private final EmailTemplateService emailTemplateService;
  private final EmailLogService emailLogService;
  private final EmailLogMapper emailLogMapper;
  private final Smtp2GoClient smtp2GoClient;
  private final SystemErrorRecorder systemErrorRecorder;

  /**
   * Sends a plain-text or HTML email and returns its email log ID (A1.3 AC12, AC14). The log keeps
   * the whole body, so a code or link that gives access must be sent with a template instead.
   */
  public UUID sendEmailBasic(EmailDetails details, EmailBody body) {
    return recordRefusal(
        null,
        () -> sendOrThrow(OutgoingEmail.basic(senderOrDefault(details.from()), details, body)));
  }

  /**
   * Sends a template filled with the values; returns the email log ID (A1.3 AC13, AC14). Pass codes
   * and links that give access as {@link SecretValue}, so the log hides them (AC18).
   */
  public UUID sendEmailTemplate(EmailDetails details, String templateKey, Map<String, ?> values) {
    return recordRefusal(
        templateKey,
        () -> {
          RenderedTemplate rendered = emailTemplateService.renderTemplate(templateKey, values);
          String sender = senderOrDefault(details.from());
          return sendOrThrow(OutgoingEmail.ofTemplate(sender, details, rendered, templateKey));
        });
  }

  /**
   * Sends each recipient their own email, so nobody sees another's address, and carries on when one
   * fails (A1.3 AC15). Every email is rendered and checked first, so a mistake in the request is
   * refused before anything is sent.
   */
  public BulkEmailResult sendBulkEmailTemplate(BulkEmailRequest request) {
    return recordRefusal(request.templateKey(), () -> sendBulk(request));
  }

  private BulkEmailResult sendBulk(BulkEmailRequest request) {
    UUID batchId = UUID.randomUUID();
    String sender = senderOrDefault(request.from());
    List<OutgoingEmail> emails =
        request.recipients().stream()
            .map(recipient -> bulkEmail(request, recipient, sender, batchId))
            .toList();
    emails.forEach(OutgoingEmailRules::requireSendable);
    List<Delivery> deliveries = emails.stream().map(this::deliver).toList();
    List<UUID> failedEmailLogIds =
        deliveries.stream()
            .filter(delivery -> !delivery.isSent())
            .map(Delivery::emailLogId)
            .toList();
    return new BulkEmailResult(
        batchId, deliveries.size() - failedEmailLogIds.size(), failedEmailLogIds);
  }

  private OutgoingEmail bulkEmail(
      BulkEmailRequest request, BulkEmailRecipient recipient, String sender, UUID batchId) {
    EmailDetails details =
        new EmailDetails(
            List.of(recipient.address()),
            null,
            null,
            sender,
            request.replyTo(),
            request.attachments());
    RenderedTemplate rendered =
        emailTemplateService.renderTemplate(request.templateKey(), recipient.values());
    return OutgoingEmail.ofTemplate(sender, details, rendered, request.templateKey())
        .inBatch(batchId);
  }

  /** Such as a missing key. Nobody may notice, because the visitor only learns that it failed. */
  private <T> T recordRefusal(String templateKey, Supplier<T> sending) {
    try {
      return sending.get();
    } catch (BusinessRuleException exception) {
      recordFailure(templateKey, "NCM couldn't send it: " + exception.getCode());
      throw exception;
    }
  }

  private void recordFailure(String templateKey, String detail) {
    String subject = templateKey == null ? "Email without a template" : templateKey;
    systemErrorRecorder.recordError(SystemErrorKind.EMAIL_FAILED, subject, detail);
  }

  private String senderOrDefault(String from) {
    if (from != null) {
      return from;
    }
    return externalServiceKeyService
        .requireKeyValue(ExternalServiceKeyName.SMTP2GO_SENDER_ADDRESS)
        .value();
  }

  private UUID sendOrThrow(OutgoingEmail email) {
    OutgoingEmailRules.requireSendable(email);
    Delivery delivery = deliver(email);
    if (!delivery.isSent()) {
      throw new ExternalServiceException(NOT_SENT, "The email couldn't be sent. Try again later.");
    }
    return delivery.emailLogId();
  }

  /** Logs the email, sends it, and logs how that went. The API key is read every time (AC6). */
  private Delivery deliver(OutgoingEmail email) {
    SecretValue apiKey =
        externalServiceKeyService.requireKeyValue(ExternalServiceKeyName.SMTP2GO_API_KEY);
    UUID emailLogId = emailLogService.recordPending(emailLogMapper.toPendingEmail(email));
    try {
      String providerEmailId = smtp2GoClient.send(apiKey, email);
      emailLogService.markSent(emailLogId, providerEmailId);
      return new Delivery(emailLogId, true);
    } catch (EmailRefusedException exception) {
      emailLogService.markFailed(emailLogId, exception.getReason());
      recordFailure(email.templateKey(), "SMTP2Go didn't accept it. Email log ID: " + emailLogId);
      return new Delivery(emailLogId, false);
    }
  }

  private record Delivery(UUID emailLogId, boolean isSent) {}
}
