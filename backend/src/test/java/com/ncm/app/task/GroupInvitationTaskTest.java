package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.group.GroupManagerRecordService;
import org.junit.jupiter.api.Test;

class GroupInvitationTaskTest {

  @Test
  void A32_AC11_startsTheCleanup() {
    GroupManagerRecordService groupManagerRecordService = mock(GroupManagerRecordService.class);

    new GroupInvitationTask(groupManagerRecordService).deleteExpiredInvitations();

    verify(groupManagerRecordService).deleteExpiredInvitations();
  }
}
