package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.GroupManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What managers do with the managers of their Groups (spec A3.3 AC4, AC5). */
@Service
@RequiredArgsConstructor
public class GroupManagerService {

  private final GroupAccessService groupAccessService;
  private final GroupManagerRecordService groupManagerRecordService;

  @PreAuthorize("@accessRules.user()")
  public List<GroupManagerResponse> findManagers(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return groupManagerRecordService.findManagers(groupId, AccountSessions.requireCurrentAccount());
  }

  @PreAuthorize("@accessRules.user()")
  public List<ManagerInvitationResponse> findInvitations(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return groupManagerRecordService.findInvitationsOfGroup(groupId);
  }

  /** AC5: another manager, or the User who leaves. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void removeManager(UUID groupId, UUID managerId) {
    groupAccessService.lockAsManager(groupId);
    groupManagerRecordService.removeManager(groupId, managerId);
  }

  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void withdrawInvitation(UUID groupId, UUID invitationId) {
    groupAccessService.lockAsManager(groupId);
    groupManagerRecordService.withdrawInvitation(groupId, invitationId);
  }

  /** A step of {@link GroupInvitationService}, which has no transaction itself. */
  @Transactional
  void addManager(UUID groupId, AccountName user) {
    groupAccessService.lockAsManager(groupId);
    groupManagerRecordService.addManager(groupId, user, AccountSessions.requireCurrentAccount());
  }

  /** A step of {@link GroupInvitationService}, which has no transaction itself. */
  @Transactional
  void saveInvitation(UUID groupId, String email) {
    groupAccessService.lockAsManager(groupId);
    groupManagerRecordService.saveInvitation(
        groupId, email, AccountSessions.requireCurrentAccount());
  }
}
