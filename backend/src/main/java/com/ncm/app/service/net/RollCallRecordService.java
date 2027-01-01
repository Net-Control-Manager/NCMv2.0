package com.ncm.app.service.net;

import com.ncm.app.dao.net.NetTemplateRepository;
import com.ncm.app.dao.net.RollCallRepository;
import com.ncm.app.dto.net.RollCallRequest;
import com.ncm.app.dto.net.RollCallResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.net.NetTemplate;
import com.ncm.app.model.net.RollCall;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.group.GroupVersions;
import com.ncm.app.util.Callsigns;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored Roll Calls of Groups. Doesn't check who is calling: the services that use it do. They
 * also lock the Group before a change, so that two at the same time can't contradict each other.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class RollCallRecordService {

  private static final int MAX_ROLL_CALLS = 50;

  private final RollCallRepository rollCallRepository;
  private final NetTemplateRepository netTemplateRepository;
  private final RollCallMapper rollCallMapper;
  private final AdminActionService adminActionService;

  /** Sorted by name. */
  public List<RollCallResponse> findRollCalls(UUID groupId) {
    return rollCallRepository.findActiveOfGroup(groupId).stream()
        .map(rollCallMapper::toResponse)
        .toList();
  }

  RollCallResponse createRollCall(UUID groupId, RollCallRequest request) {
    if (rollCallRepository.countActiveOfGroup(groupId) >= MAX_ROLL_CALLS) {
      throw new BusinessRuleException(
          "TOO_MANY_ROLL_CALLS",
          "A Group can have at most %d Roll Calls.".formatted(MAX_ROLL_CALLS));
    }
    RollCall created =
        rollCallRepository.save(
            new RollCall(groupId, request.name().strip(), toCallsigns(request.callsigns())));
    adminActionService.recordIfImpersonated(ImpersonatedChange.ROLL_CALL_CREATED, created.getId());
    return rollCallMapper.toResponse(created);
  }

  RollCallResponse changeRollCall(
      UUID groupId, UUID id, long seenVersion, RollCallRequest request) {
    RollCall rollCall = findRollCall(groupId, id, seenVersion);
    rollCall.change(request.name().strip(), toCallsigns(request.callsigns()));
    adminActionService.recordIfImpersonated(ImpersonatedChange.ROLL_CALL_CHANGED, id);
    return rollCallMapper.toResponse(rollCallRepository.saveAndFlush(rollCall));
  }

  /**
   * A3.4 AC8: the Net Templates that used it then have none. They get a new version, so nobody who
   * has one of them open brings the Roll Call back.
   */
  void deleteRollCall(UUID groupId, UUID id, long seenVersion) {
    findRollCall(groupId, id, seenVersion).markDeleted();
    netTemplateRepository.findActiveWithRollCall(id).forEach(NetTemplate::removeRollCall);
    adminActionService.recordIfImpersonated(ImpersonatedChange.ROLL_CALL_DELETED, id);
  }

  private RollCall findRollCall(UUID groupId, UUID id, long seenVersion) {
    RollCall rollCall =
        rollCallRepository
            .findActiveOfGroupById(groupId, id)
            .orElseThrow(() -> new NotFoundException("This Roll Call doesn't exist any more."));
    GroupVersions.requireUnchanged(rollCall.getVersion(), seenVersion);
    return rollCall;
  }

  /** A3.4 AC7. */
  private static List<String> toCallsigns(List<String> typed) {
    List<String> callsigns = typed.stream().map(Callsigns::normalize).toList();
    if (callsigns.stream().distinct().count() < callsigns.size()) {
      throw new BusinessRuleException(
          "CALLSIGN_TWICE", "Each callsign can be in a Roll Call only once.");
    }
    return callsigns;
  }
}
