package com.ncm.app.task;

import com.ncm.app.service.email.EmailLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class EmailLogTask {

  private final EmailLogService emailLogService;

  /** Every night at 03:00 server time. */
  @Scheduled(cron = "0 0 3 * * *")
  void deleteExpiredEmailLogs() {
    emailLogService.deleteExpiredEmailLogs();
  }
}
