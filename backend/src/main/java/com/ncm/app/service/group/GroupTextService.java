package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.GroupTextRequest;
import com.ncm.app.dto.group.GroupTextResponse;
import com.ncm.app.dto.group.SeenGroupText;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How managers see and change the Preambles and Closings of their Groups (spec A3.5). */
@Service
@RequiredArgsConstructor
public class GroupTextService {

  private final GroupAccessService groupAccessService;
  private final GroupTextRecordService groupTextRecordService;

  /** A3.5 AC1: sorted by name. */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public List<GroupTextResponse> findTexts(GroupTextKind kind, UUID groupId) {
    groupAccessService.requireManager(groupId);
    return groupTextRecordService.findTexts(kind, groupId);
  }

  /** A3.5 AC4: only the allowed formatting is stored. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public GroupTextResponse createText(GroupTextKind kind, UUID groupId, GroupTextRequest request) {
    groupAccessService.lockAsManager(groupId);
    UUID userId = AccountSessions.requireCurrentAccount().id();
    return groupTextRecordService.createText(kind, groupId, userId, request);
  }

  /** A3.5 AC4, AC6: refused if someone else changed it first. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public GroupTextResponse changeText(
      GroupTextKind kind, UUID groupId, SeenGroupText seen, GroupTextRequest request) {
    groupAccessService.lockAsManager(groupId);
    return groupTextRecordService.changeText(kind, groupId, seen, request);
  }

  /** A3.5 AC2: only marked deleted. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void deleteText(GroupTextKind kind, UUID groupId, SeenGroupText seen) {
    groupAccessService.lockAsManager(groupId);
    groupTextRecordService.deleteText(kind, groupId, seen);
  }
}
