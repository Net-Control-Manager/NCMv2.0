package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.ChangeGroupInformationRequest;
import com.ncm.app.dto.group.CreateGroupRequest;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What Users do with their own Groups (spec A3.2, A3.3). */
@Slf4j
@Service
@RequiredArgsConstructor
public class GroupService {

  private final GroupAccessService groupAccessService;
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

  @PreAuthorize("@accessRules.user()")
  public GroupResponse getGroup(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return groupRecordService.getGroup(groupId);
  }

  /** A3.3 AC2. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public GroupResponse changeInformation(UUID groupId, ChangeGroupInformationRequest request) {
    groupAccessService.lockAsManager(groupId);
    return groupRecordService.changeInformation(
        groupId, AccountSessions.requireCurrentAccount(), request);
  }

  /**
   * The first step of {@link GroupDeletionService#deleteGroup}, which has no transaction itself.
   * Returns the other active managers.
   */
  @Transactional
  List<AccountName> markDeleted(UUID groupId) {
    groupAccessService.lockAsManager(groupId);
    return groupRecordService.markDeleted(groupId, AccountSessions.requireCurrentAccount());
  }

  /** The last step of {@link GroupLogoService#changeLogo}, which has no transaction itself. */
  @Transactional
  void saveLogo(UUID groupId, byte[] logo, UUID seenVersion) {
    groupAccessService.lockAsManager(groupId);
    groupRecordService.saveLogo(groupId, logo, seenVersion);
  }
}
