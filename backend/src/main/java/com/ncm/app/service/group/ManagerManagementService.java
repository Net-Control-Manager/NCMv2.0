package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.ListedManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.service.adminaction.AdminActionService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What Admins do with the managers of any Group (spec A3.7 AC2). */
@Service
@RequiredArgsConstructor
public class ManagerManagementService {

  private final GroupRecordService groupRecordService;
  private final GroupManagerRecordService groupManagerRecordService;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<ListedManagerResponse> findManagers(UUID groupId) {
    groupRecordService.requireActiveOrDeletedGroup(groupId);
    return groupManagerRecordService.findManagersForAdmin(groupId);
  }

  /** As the managers see them, so also those that were ended (spec A3.3 §6). */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<ManagerInvitationResponse> findInvitations(UUID groupId) {
    groupRecordService.requireActiveOrDeletedGroup(groupId);
    return groupManagerRecordService.findInvitationsOfGroup(groupId);
  }

  /** Never the last active one, as for a manager (spec A3.3 AC5). */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void removeManager(UUID groupId, UUID managerId) {
    AccountName removed = groupManagerRecordService.removeManager(groupId, managerId);
    adminActionService.recordAction(
        AdminActionKind.GROUP_MANAGER_REMOVED, groupId.toString(), detailOf(removed));
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void withdrawInvitation(UUID groupId, UUID invitationId) {
    groupManagerRecordService.withdrawInvitation(groupId, invitationId);
    adminActionService.recordAction(AdminActionKind.GROUP_INVITATION_WITHDRAWN, groupId.toString());
  }

  /** A step of {@link GroupInvitationService}, which has no transaction itself. */
  @Transactional
  void addManager(UUID groupId, AccountName user) {
    groupManagerRecordService.addManager(groupId, user, AccountSessions.requireCurrentAccount());
    adminActionService.recordAction(
        AdminActionKind.GROUP_MANAGER_ADDED, groupId.toString(), detailOf(user));
  }

  /** A step of {@link GroupInvitationService}, which has no transaction itself. */
  @Transactional
  void saveInvitation(UUID groupId, String email) {
    groupManagerRecordService.saveInvitation(
        groupId, email, AccountSessions.requireCurrentAccount());
    adminActionService.recordAction(AdminActionKind.GROUP_MANAGER_INVITED, groupId.toString());
  }

  private static String detailOf(AccountName user) {
    return "User: " + user.id();
  }
}
