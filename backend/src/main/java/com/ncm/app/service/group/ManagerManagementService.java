package com.ncm.app.service.group;

import com.ncm.app.dto.group.ListedManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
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
}
