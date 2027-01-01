package com.ncm.app.service.systemstatus;

import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.exception.UnexpectedErrorEvent;
import com.ncm.app.model.systemstatus.SystemErrorOccurrence;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Remembers what went wrong, for the Admins (spec A2.7 AC22). Recording never waits and never
 * fails. It is stored in the background, so a rollback of the work that failed can't take it along.
 * Never pass personal data, nor the message of an exception, which can hold some (AC21).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemErrorRecorder {

  private static final String OWN_PACKAGE = "com.ncm.";
  private static final int MAX_DETAIL_LENGTH = 20_000;

  private final SystemErrorService systemErrorService;
  private final WaitingRecords<SystemErrorOccurrence> waitingErrors = new WaitingRecords<>();

  /**
   * @param subject what it happened to, as {@link SystemErrorKind} says. Together with the kind it
   *     decides whether this is a new error or a repeated one
   */
  public void recordError(SystemErrorKind kind, String subject, String detail) {
    String shortDetail = detail.substring(0, Math.min(detail.length(), MAX_DETAIL_LENGTH));
    waitingErrors.add(new SystemErrorOccurrence(kind.name(), subject, shortDetail, Instant.now()));
  }

  /** For work without a visitor. Leaves out what was recorded as another kind where it happened. */
  public void recordIfUnexpected(RuntimeException exception) {
    if (exception instanceof BusinessRuleException
        || exception instanceof ExternalServiceException) {
      return;
    }
    recordUnexpectedError(exception, "");
  }

  @EventListener
  void recordUnexpectedError(UnexpectedErrorEvent event) {
    recordUnexpectedError(event.exception(), "Error ID: " + event.errorId() + "\n");
  }

  /** Also stores the last errors when NCM stops. */
  @PreDestroy
  public void storeWaitingErrors() {
    waitingErrors.storeAll(this::store);
  }

  private void store(List<SystemErrorOccurrence> errors, int lostCount) {
    if (lostCount > 0) {
      log.error("{} errors weren't recorded, because there were too many", lostCount);
    }
    systemErrorService.addOccurrences(errors);
  }

  private void recordUnexpectedError(Throwable exception, String firstLine) {
    recordError(
        SystemErrorKind.UNEXPECTED_ERROR,
        exception.getClass().getSimpleName() + placeOf(exception),
        firstLine + ExceptionSummary.withoutMessages(exception));
  }

  /** The method of NCM in which it happened, or that called what failed. */
  private static String placeOf(Throwable exception) {
    return Arrays.stream(exception.getStackTrace())
        .filter(frame -> frame.getClassName().startsWith(OWN_PACKAGE))
        .filter(frame -> !frame.getClassName().contains("$$")) // Spring's generated classes
        .findFirst()
        .map(frame ->
            " in "
                + frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1)
                + "."
                + frame.getMethodName())
        .orElse("");
  }
}
