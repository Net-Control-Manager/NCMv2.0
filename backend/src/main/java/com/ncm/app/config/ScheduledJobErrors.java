package com.ncm.app.config;

import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.exception.UnexpectedErrorEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.task.ThreadPoolTaskSchedulerCustomizer;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Component;

/** A failed job has no visitor who sees it, so the Admins must (spec A2.7 AC22). */
@Slf4j
@Component
@RequiredArgsConstructor
class ScheduledJobErrors implements ThreadPoolTaskSchedulerCustomizer {

  private final ApplicationEventPublisher eventPublisher;

  /** The job runs again at its next time. */
  @Override
  public void customize(ThreadPoolTaskScheduler taskScheduler) {
    taskScheduler.setErrorHandler(this::report);
  }

  private void report(Throwable exception) {
    UUID errorId = UUID.randomUUID();
    log.error("Failed job, error {}: {}", errorId, ExceptionSummary.withoutMessages(exception));
    eventPublisher.publishEvent(new UnexpectedErrorEvent(errorId, exception));
  }
}
