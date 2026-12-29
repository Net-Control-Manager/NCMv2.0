package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.systemstatus.SystemLogService;
import com.ncm.app.service.systemstatus.SystemLogWriter;
import org.junit.jupiter.api.Test;

class SystemLogTaskTest {

  private final SystemLogWriter systemLogWriter = mock(SystemLogWriter.class);
  private final SystemLogService systemLogService = mock(SystemLogService.class);
  private final SystemLogTask task = new SystemLogTask(systemLogWriter, systemLogService);

  @Test
  void AC20_storesTheWaitingLines() {
    task.storeWaitingLines();

    verify(systemLogWriter).storeWaitingLines();
  }

  @Test
  void AC20_startsTheDeletionOfOldLines() {
    task.deleteExpiredLines();

    verify(systemLogService).deleteExpiredLines();
  }
}
