package com.ncm.app.service.net;

import com.ncm.app.dto.net.RollCallRequest;
import com.ncm.app.dto.net.RollCallResponse;
import com.ncm.app.service.group.GroupAccessService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How managers see and change the Roll Calls of their Groups (spec A3.4). */
@Service
@RequiredArgsConstructor
public class RollCallService {

  private final GroupAccessService groupAccessService;
  private final RollCallRecordService rollCallRecordService;

  /** A3.4 AC1: sorted by name. */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public List<RollCallResponse> findRollCalls(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return rollCallRecordService.findRollCalls(groupId);
  }

  /** A3.4 AC7. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public RollCallResponse createRollCall(UUID groupId, RollCallRequest request) {
    groupAccessService.lockAsManager(groupId);
    return rollCallRecordService.createRollCall(groupId, request);
  }

  /** A3.4 AC7, AC9: refused if someone else changed it first. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public RollCallResponse changeRollCall(
      UUID groupId, UUID rollCallId, long seenVersion, RollCallRequest request) {
    groupAccessService.lockAsManager(groupId);
    return rollCallRecordService.changeRollCall(groupId, rollCallId, seenVersion, request);
  }

  /** A3.4 AC8: only marked deleted. Net Templates that used it then have none. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void deleteRollCall(UUID groupId, UUID rollCallId, long seenVersion) {
    groupAccessService.lockAsManager(groupId);
    rollCallRecordService.deleteRollCall(groupId, rollCallId, seenVersion);
  }
}
