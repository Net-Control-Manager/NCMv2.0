package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.email.EmailLogService;
import org.junit.jupiter.api.Test;

class EmailLogTaskTest {

  @Test
  void AC17_startsTheCleanup() {
    EmailLogService emailLogService = mock(EmailLogService.class);

    new EmailLogTask(emailLogService).deleteExpiredEmailLogs();

    verify(emailLogService).deleteExpiredEmailLogs();
  }
}
