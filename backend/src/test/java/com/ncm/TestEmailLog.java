package com.ncm;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.service.email.EmailLogService;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

/** Reads the email log as an Admin, for tests in which nobody is logged in. */
@Component
@RequiredArgsConstructor
public class TestEmailLog {

  private final EmailLogService emailLogService;
  private final TestLogin testLogin;

  public Page<EmailLogSummaryResponse> searchEmailLogs(
      EmailLogSearchCriteria criteria, Pageable pageable) {
    return asAdmin(() -> emailLogService.searchEmailLogs(criteria, pageable));
  }

  public EmailLogResponse getEmailLog(UUID id) {
    return asAdmin(() -> emailLogService.getEmailLog(id));
  }

  private <T> T asAdmin(Supplier<T> action) {
    AtomicReference<T> result = new AtomicReference<>();
    try {
      testLogin.runWithCode(
          new AccountName(AccountKind.ADMIN, UUID.randomUUID()), () -> result.set(action.get()));
    } catch (RuntimeException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
    return result.get();
  }
}
