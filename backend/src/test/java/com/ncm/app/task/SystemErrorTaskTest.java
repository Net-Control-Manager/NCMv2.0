package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import org.junit.jupiter.api.Test;

class SystemErrorTaskTest {

  @Test
  void AC22_storesTheWaitingErrors() {
    SystemErrorRecorder systemErrorRecorder = mock(SystemErrorRecorder.class);

    new SystemErrorTask(systemErrorRecorder).storeWaitingErrors();

    verify(systemErrorRecorder).storeWaitingErrors();
  }
}
