package com.ncm.app.task;

import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SystemErrorTask {

  private final SystemErrorRecorder systemErrorRecorder;

  /** One second after the last time has ended. */
  @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
  void storeWaitingErrors() {
    systemErrorRecorder.storeWaitingErrors();
  }
}
