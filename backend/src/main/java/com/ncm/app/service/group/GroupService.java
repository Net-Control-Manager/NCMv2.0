package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.CreateGroupRequest;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** What Users do with their own Groups (spec A3.2). */
@Slf4j
@Service
@RequiredArgsConstructor
public class GroupService {

  private final GroupRecordService groupRecordService;

  /** AC2: the Groups that the User manages. */
  @PreAuthorize("@accessRules.user()")
  public List<GroupSummaryResponse> findGroups() {
    return groupRecordService.findGroupsOf(AccountSessions.requireCurrentAccount());
  }

  /** AC13: has no transaction, so the log never names a Group that wasn't saved after all. */
  @PreAuthorize("@accessRules.user()")
  public GroupResponse createGroup(CreateGroupRequest request) {
    AccountName user = AccountSessions.requireCurrentAccount();
    GroupResponse group = groupRecordService.createGroup(user, request);
    log.info("Group {} created by User {}", group.id(), user.id());
    return group;
  }
}
