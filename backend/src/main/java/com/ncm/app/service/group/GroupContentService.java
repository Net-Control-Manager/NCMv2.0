package com.ncm.app.service.group;

import com.ncm.app.dto.group.GroupTextResponse;
import com.ncm.app.dto.net.NetTemplateResponse;
import com.ncm.app.dto.net.RollCallResponse;
import com.ncm.app.service.net.NetTemplateRecordService;
import com.ncm.app.service.net.RollCallRecordService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What Admins see of a Group but can't change (spec A3.7 AC3). Who needs a change acts as a manager
 * of the Group. Also shows a deleted Group.
 */
@Service
@RequiredArgsConstructor
public class GroupContentService {

  private final GroupRecordService groupRecordService;
  private final GroupTextRecordService groupTextRecordService;
  private final NetTemplateRecordService netTemplateRecordService;
  private final RollCallRecordService rollCallRecordService;

  /** Always a PNG that NCM itself made. */
  @PreAuthorize("@accessRules.admin()")
  public byte[] getLogo(UUID groupId) {
    return groupRecordService.getLogo(groupId);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<GroupTextResponse> findTexts(GroupTextKind kind, UUID groupId) {
    groupRecordService.requireActiveOrDeletedGroup(groupId);
    return groupTextRecordService.findTexts(kind, groupId);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<NetTemplateResponse> findNetTemplates(UUID groupId) {
    groupRecordService.requireActiveOrDeletedGroup(groupId);
    return netTemplateRecordService.findNetTemplates(groupId);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public List<RollCallResponse> findRollCalls(UUID groupId) {
    groupRecordService.requireActiveOrDeletedGroup(groupId);
    return rollCallRecordService.findRollCalls(groupId);
  }
}
