package com.ncm.app.service.email;

import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * For requests from guests whose answer must not reveal whether an address has an account (spec
 * A2.2 AC8, AC13). The answer doesn't wait for the email, so neither its timing nor a failed email
 * gives anything away.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BackgroundEmailService {

  private final AsyncTaskExecutor applicationTaskExecutor;
  private final SystemErrorRecorder systemErrorRecorder;

  /**
   * Returns at once. Look the address up inside {@code email} too, because that also takes time. An
   * email that fails, or is still waiting when NCM stops, is lost: the person can ask again (AC20).
   * Like every email, it is refused inside a transaction (decision 0003).
   */
  @Transactional(propagation = Propagation.NEVER)
  public void sendInBackground(Runnable email) {
    applicationTaskExecutor.execute(() -> sendOrLogFailure(email));
  }

  /**
   * Like {@link #sendInBackground}, one after the other, so that many emails don't hold up those of
   * other requests. One that fails doesn't stop the next one.
   */
  @Transactional(propagation = Propagation.NEVER)
  public void sendAllInBackground(List<Runnable> emails) {
    applicationTaskExecutor.execute(() -> emails.forEach(this::sendOrLogFailure));
  }

  /** Without the exception's message, which can hold an email address. */
  private void sendOrLogFailure(Runnable email) {
    try {
      email.run();
    } catch (RuntimeException exception) {
      log.error("A background email failed: {}", ExceptionSummary.withoutMessages(exception));
      systemErrorRecorder.recordIfUnexpected(exception);
    }
  }
}
