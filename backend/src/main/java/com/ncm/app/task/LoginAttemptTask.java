package com.ncm.app.task;

import com.ncm.app.service.login.LoginPauseService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LoginAttemptTask {

  private final LoginPauseService loginPauseService;

  /** Every night at 03:15 server time. */
  @Scheduled(cron = "0 15 3 * * *")
  void deleteExpiredAttempts() {
    loginPauseService.deleteExpiredAttempts();
  }
}
