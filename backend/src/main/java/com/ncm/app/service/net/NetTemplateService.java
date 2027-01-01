package com.ncm.app.service.net;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.net.NetTemplateRequest;
import com.ncm.app.dto.net.NetTemplateResponse;
import com.ncm.app.service.group.GroupAccessService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How managers see and change the Net Templates of their Groups (spec A3.4). */
@Service
@RequiredArgsConstructor
public class NetTemplateService {

  private final GroupAccessService groupAccessService;
  private final NetTemplateRecordService netTemplateRecordService;

  /** A3.4 AC1: sorted by name. */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public List<NetTemplateResponse> findNetTemplates(UUID groupId) {
    groupAccessService.requireManager(groupId);
    return netTemplateRecordService.findNetTemplates(groupId);
  }

  /** A3.4 AC2 to AC6. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public NetTemplateResponse createNetTemplate(UUID groupId, NetTemplateRequest request) {
    groupAccessService.lockAsManager(groupId);
    return netTemplateRecordService.createNetTemplate(actingManager(groupId), request);
  }

  /** A3.4 AC2 to AC6, AC9: refused if someone else changed it first. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public NetTemplateResponse changeNetTemplate(
      UUID groupId, UUID netTemplateId, long seenVersion, NetTemplateRequest request) {
    groupAccessService.lockAsManager(groupId);
    return netTemplateRecordService.changeNetTemplate(
        actingManager(groupId), netTemplateId, seenVersion, request);
  }

  /** A3.4 AC8: only marked deleted. */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public void deleteNetTemplate(UUID groupId, UUID netTemplateId, long seenVersion) {
    groupAccessService.lockAsManager(groupId);
    netTemplateRecordService.deleteNetTemplate(groupId, netTemplateId, seenVersion);
  }

  private static ActingManager actingManager(UUID groupId) {
    return new ActingManager(groupId, AccountSessions.requireCurrentAccount());
  }
}
