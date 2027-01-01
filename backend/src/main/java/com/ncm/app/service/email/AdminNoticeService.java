package com.ncm.app.service.email;

import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Tells all Admins about something that needs their attention (spec A2.3 AC15). */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminNoticeService {

  /** The reason in an email, if only the log can say more. */
  public static final String UNEXPECTED_ERROR = "Unexpected error. NCM's log has the details.";

  private final AdminAccountRepository adminAccountRepository;
  private final EmailService emailService;
  private final SystemErrorRecorder systemErrorRecorder;

  /**
   * One email for each Admin, so nobody sees another's address. A failed email is only logged.
   * Someone who was invited but hasn't completed the setup gets none: the address may be wrong.
   * Like every email, it is refused inside a transaction (decision 0003).
   *
   * @return whether at least one Admin got it
   */
  @Transactional(propagation = Propagation.NEVER)
  public boolean sendToAdmins(String templateKey, Map<String, ?> values) {
    long sent =
        adminAccountRepository.findActiveEmailsWithCompletedSetup().stream()
            .filter(email -> sendOrLogFailure(email, templateKey, values))
            .count();
    return sent > 0;
  }

  /** Without the exception's message, which can hold an email address. */
  private boolean sendOrLogFailure(String email, String templateKey, Map<String, ?> values) {
    EmailDetails details = new EmailDetails(List.of(email), null, null, null, null, null);
    try {
      emailService.sendEmailTemplate(details, templateKey, values);
      return true;
    } catch (RuntimeException exception) {
      log.error(
          "The email {} to an Admin failed: {}",
          templateKey,
          ExceptionSummary.withoutMessages(exception));
      systemErrorRecorder.recordIfUnexpected(exception);
      return false;
    }
  }
}
