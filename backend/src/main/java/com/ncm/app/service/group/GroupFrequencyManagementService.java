package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.ChangeGroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.ReorderGroupFrequenciesRequest;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.service.adminaction.AdminActionService;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How Admins change the frequencies of any Group (spec A3.7 AC2). They can choose the default Bands
 * and those that the Group already uses, but no custom Band of someone else.
 */
@Service
@RequiredArgsConstructor
public class GroupFrequencyManagementService {

  private final GroupRecordService groupRecordService;
  private final GroupFrequencyRecordService groupFrequencyRecordService;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public GroupFrequencyResponse addFrequency(UUID groupId, GroupFrequencyRequest request) {
    return changeAndRecord(
        groupId,
        () ->
            groupFrequencyRecordService.addFrequency(
                groupId, AccountSessions.requireCurrentAccount(), request));
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public GroupFrequencyResponse changeFrequency(
      UUID groupId, UUID frequencyId, ChangeGroupFrequencyRequest request) {
    return changeAndRecord(
        groupId,
        () ->
            groupFrequencyRecordService.changeFrequency(
                groupId, AccountSessions.requireCurrentAccount(), frequencyId, request));
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public List<GroupFrequencyResponse> reorderFrequencies(
      UUID groupId, ReorderGroupFrequenciesRequest request) {
    return changeAndRecord(
        groupId,
        () -> groupFrequencyRecordService.reorderFrequencies(groupId, request.frequencies()));
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void removeFrequency(UUID groupId, UUID frequencyId, long seenVersion) {
    groupRecordService.lockGroup(groupId);
    groupFrequencyRecordService.removeFrequency(groupId, frequencyId, seenVersion);
    recordChange(groupId);
  }

  private <T> T changeAndRecord(UUID groupId, Supplier<T> change) {
    groupRecordService.lockGroup(groupId);
    T changed = change.get();
    recordChange(groupId);
    return changed;
  }

  private void recordChange(UUID groupId) {
    adminActionService.recordAction(AdminActionKind.GROUP_FREQUENCIES_CHANGED, groupId.toString());
  }
}
