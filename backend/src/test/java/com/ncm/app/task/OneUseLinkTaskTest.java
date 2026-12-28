package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.account.OneUseLinkService;
import org.junit.jupiter.api.Test;

class OneUseLinkTaskTest {

  @Test
  void startsTheCleanup() {
    OneUseLinkService oneUseLinkService = mock(OneUseLinkService.class);

    new OneUseLinkTask(oneUseLinkService).deleteExpiredLinks();

    verify(oneUseLinkService).deleteExpiredLinks();
  }
}
