package com.ncm.app.task;

import com.ncm.app.service.group.GroupManagerRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class GroupInvitationTask {

  private final GroupManagerRecordService groupManagerRecordService;

  /** Every night at 03:35 server time. */
  @Scheduled(cron = "0 35 3 * * *")
  void deleteExpiredInvitations() {
    groupManagerRecordService.deleteExpiredInvitations();
  }
}
