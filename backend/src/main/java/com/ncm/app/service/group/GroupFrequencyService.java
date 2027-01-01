package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.ChangeGroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.ReorderGroupFrequenciesRequest;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How managers change the frequencies of their Groups (spec A3.3 AC3). */
@Service
@RequiredArgsConstructor
public class GroupFrequencyService {

  private final GroupAccessService groupAccessService;
  private final GroupFrequencyRecordService groupFrequencyRecordService;

  @PreAuthorize("@accessRules.user()")
  @Transactional
  public GroupFrequencyResponse addFrequency(UUID groupId, GroupFrequencyRequest request) {
    groupAccessService.lockAsManager(groupId);
    return groupFrequencyRecordService.addFrequency(
        groupId, AccountSessions.requireCurrentAccount(), request);
  }

  @PreAuthorize("@accessRules.user()")
  @Transactional
  public GroupFrequencyResponse changeFrequency(
      UUID groupId, UUID frequencyId, ChangeGroupFrequencyRequest request) {
    groupAccessService.lockAsManager(groupId);
    return groupFrequencyRecordService.changeFrequency(
        groupId, AccountSessions.requireCurrentAccount(), frequencyId, request);
  }

  @PreAuthorize("@accessRules.user()")
  @Transactional
  public List<GroupFrequencyResponse> reorderFrequencies(
      UUID groupId, ReorderGroupFrequenciesRequest request) {
    groupAccessService.lockAsManager(groupId);
    return groupFrequencyRecordService.reorderFrequencies(groupId, request.frequencies());
  }

  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void removeFrequency(UUID groupId, UUID frequencyId, long seenVersion) {
    groupAccessService.lockAsManager(groupId);
    groupFrequencyRecordService.removeFrequency(groupId, frequencyId, seenVersion);
  }
}
