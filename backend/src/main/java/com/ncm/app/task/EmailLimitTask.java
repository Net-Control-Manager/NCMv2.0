package com.ncm.app.task;

import com.ncm.app.service.email.EmailLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class EmailLimitTask {

  private final EmailLimitService emailLimitService;

  /** Every night at 03:25 server time. */
  @Scheduled(cron = "0 25 3 * * *")
  void deleteExpiredCounts() {
    emailLimitService.deleteExpiredCounts();
  }
}
