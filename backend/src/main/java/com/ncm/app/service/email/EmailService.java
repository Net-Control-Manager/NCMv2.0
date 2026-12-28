package com.ncm.app.service.email;

import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.util.Map;
import java.util.UUID;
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

  static final String NOT_SENT = "EMAIL_NOT_SENT";

  private final ExternalServiceKeyService externalServiceKeyService;
  private final EmailTemplateService emailTemplateService;
  private final EmailLogService emailLogService;
  private final EmailLogMapper emailLogMapper;
  private final Smtp2GoClient smtp2GoClient;

  /** Sends a plain-text or HTML email and returns its email log ID (A1.3 AC12, AC14). */
  public UUID sendEmailBasic(EmailDetails details, EmailBody body) {
    return send(new OutgoingEmail(senderOf(details), details, body, null, null));
  }

  /** Sends a template filled with the values; returns the email log ID (A1.3 AC13, AC14). */
  public UUID sendEmailTemplate(EmailDetails details, String templateKey, Map<String, ?> values) {
    EmailBody body = emailTemplateService.renderTemplate(templateKey, values);
    return send(new OutgoingEmail(senderOf(details), details, body, templateKey, null));
  }

  private String senderOf(EmailDetails details) {
    if (details.from() != null) {
      return details.from();
    }
    return externalServiceKeyService
        .requireKeyValue(ExternalServiceKeyName.SMTP2GO_SENDER_ADDRESS)
        .value();
  }

  private UUID send(OutgoingEmail email) {
    OutgoingEmailRules.requireSendable(email);
    SecretValue apiKey =
        externalServiceKeyService.requireKeyValue(ExternalServiceKeyName.SMTP2GO_API_KEY);
    UUID emailLogId = emailLogService.recordPending(emailLogMapper.toPendingEmail(email));
    String providerEmailId = sendOrMarkFailed(apiKey, email, emailLogId);
    emailLogService.markSent(emailLogId, providerEmailId);
    return emailLogId;
  }

  private String sendOrMarkFailed(SecretValue apiKey, OutgoingEmail email, UUID emailLogId) {
    try {
      return smtp2GoClient.send(apiKey, email);
    } catch (EmailRefusedException exception) {
      emailLogService.markFailed(emailLogId, exception.getReason());
      throw new ExternalServiceException(NOT_SENT, "The email couldn't be sent. Try again later.");
    }
  }
}
