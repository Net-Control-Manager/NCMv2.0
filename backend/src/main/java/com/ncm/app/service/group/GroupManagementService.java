package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.group.GroupListRepository;
import com.ncm.app.dto.group.ChangeGroupNamesRequest;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSearchRequest;
import com.ncm.app.dto.group.ListedGroupResponse;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.service.SortRules;
import com.ncm.app.service.adminaction.AdminActionService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What Admins do with all Groups (spec A3.7). */
@Service
@RequiredArgsConstructor
public class GroupManagementService {

  private static final int MAX_USED_GROUP_TYPES = 100;
  private static final Map<String, String> SORT_COLUMNS =
      Map.of(
          "name", "lower(name)",
          "callsign", "upper(callsign)",
          "groupType", "lower(group_type)",
          "dateAdded", "date_added",
          "activeManagerCount", "active_manager_count");

  private final GroupListRepository groupListRepository;
  private final GroupRecordService groupRecordService;
  private final GroupMapper groupMapper;
  private final AdminActionService adminActionService;

  /** AC1: also finds deleted Groups. */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<ListedGroupResponse> searchGroups(GroupSearchRequest request, Pageable pageable) {
    return groupListRepository
        .search(
            groupMapper.toFilter(request),
            SortRules.sortedPageOfColumns(pageable, SORT_COLUMNS, "id"))
        .map(groupMapper::toListedGroup);
  }

  /** AC1: the names to filter by, also of Group Types that a User typed or that were removed. */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<String> findUsedGroupTypes() {
    return groupListRepository.findUsedGroupTypes(MAX_USED_GROUP_TYPES);
  }

  /** Also a deleted one, so an Admin sees what they restore. */
  @PreAuthorize("@accessRules.admin()")
  public GroupResponse getGroup(UUID groupId) {
    return groupRecordService.getActiveOrDeletedGroup(groupId);
  }

  /** AC2. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public GroupResponse changeNames(UUID groupId, ChangeGroupNamesRequest request) {
    GroupResponse changed =
        groupRecordService.changeNames(groupId, AccountSessions.requireCurrentAccount(), request);
    adminActionService.recordAction(AdminActionKind.GROUP_INFORMATION_CHANGED, groupId.toString());
    return changed;
  }

  /** AC4: changes and records nothing if it isn't deleted any more. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public GroupResponse restoreGroup(UUID groupId) {
    if (groupRecordService.restoreGroup(groupId)) {
      adminActionService.recordAction(AdminActionKind.GROUP_RESTORED, groupId.toString());
    }
    return groupRecordService.getGroup(groupId);
  }
}
