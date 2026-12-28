package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.email.EmailLimitService;
import org.junit.jupiter.api.Test;

class EmailLimitTaskTest {

  @Test
  void startsTheCleanup() {
    EmailLimitService emailLimitService = mock(EmailLimitService.class);

    new EmailLimitTask(emailLimitService).deleteExpiredCounts();

    verify(emailLimitService).deleteExpiredCounts();
  }
}
