package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.login.LoginPauseService;
import org.junit.jupiter.api.Test;

class LoginAttemptTaskTest {

  @Test
  void startsTheCleanup() {
    LoginPauseService loginPauseService = mock(LoginPauseService.class);

    new LoginAttemptTask(loginPauseService).deleteExpiredAttempts();

    verify(loginPauseService).deleteExpiredAttempts();
  }
}
