package com.ncm.app.task;

import com.ncm.app.service.systemstatus.SystemLogService;
import com.ncm.app.service.systemstatus.SystemLogWriter;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SystemLogTask {

  private final SystemLogWriter systemLogWriter;
  private final SystemLogService systemLogService;

  /** One second after the last time has ended. */
  @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
  void storeWaitingLines() {
    systemLogWriter.storeWaitingLines();
  }

  /** Every night at 03:30 server time. */
  @Scheduled(cron = "0 30 3 * * *")
  void deleteExpiredLines() {
    systemLogService.deleteExpiredLines();
  }
}
