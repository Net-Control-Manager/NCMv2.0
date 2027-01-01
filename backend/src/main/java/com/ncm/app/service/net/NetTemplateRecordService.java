package com.ncm.app.service.net;

import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dao.net.NetTemplateRepository;
import com.ncm.app.dao.net.NetTypeRepository;
import com.ncm.app.dao.net.RollCallRepository;
import com.ncm.app.dto.net.ChosenOrTypedRequest;
import com.ncm.app.dto.net.NetTemplateFrequencyRequest;
import com.ncm.app.dto.net.NetTemplateRequest;
import com.ncm.app.dto.net.NetTemplateResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.DefaultOrCustomEntry;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.net.BandFrequency;
import com.ncm.app.model.net.NetTemplate;
import com.ncm.app.model.net.NetTemplateSettings;
import com.ncm.app.model.net.NetType;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.group.GroupVersions;
import com.ncm.app.util.Texts;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored Net Templates of Groups. Doesn't check who is calling: the services that use it do.
 * They also lock the Group before a change, so that two at the same time can't contradict each
 * other.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class NetTemplateRecordService {

  private static final int MAX_NET_TEMPLATES = 50;

  private final NetTemplateRepository netTemplateRepository;
  private final RollCallRepository rollCallRepository;
  private final NetTypeRepository netTypeRepository;
  private final BandRepository bandRepository;
  private final NetChoiceService netChoiceService;
  private final NetTemplateMapper netTemplateMapper;
  private final AdminActionService adminActionService;

  /** Sorted by name. Also with Bands and Net Types that can't be chosen any more. */
  public List<NetTemplateResponse> findNetTemplates(UUID groupId) {
    return toResponses(netTemplateRepository.findActiveOfGroup(groupId));
  }

  NetTemplateResponse createNetTemplate(ActingManager manager, NetTemplateRequest request) {
    if (netTemplateRepository.countActiveOfGroup(manager.groupId()) >= MAX_NET_TEMPLATES) {
      throw new BusinessRuleException(
          "TOO_MANY_NET_TEMPLATES",
          "A Group can have at most %d Net Templates.".formatted(MAX_NET_TEMPLATES));
    }
    NetTemplateSettings settings = findSettings(manager, request, Set.of(), Set.of());
    NetTemplate created =
        new NetTemplate(
            manager.groupId(),
            request.name().strip(),
            request.defaultNetName().strip(),
            settings.netTypeId());
    created.changeSettings(settings);
    netTemplateRepository.saveAndFlush(created);
    adminActionService.recordIfImpersonated(
        ImpersonatedChange.NET_TEMPLATE_CREATED, created.getId());
    return toResponse(created);
  }

  /** A3.4 AC9. Its Net Type and Bands can stay, also if they can't be chosen any more. */
  NetTemplateResponse changeNetTemplate(
      ActingManager manager, UUID id, long seenVersion, NetTemplateRequest request) {
    NetTemplate template = findNetTemplate(manager.groupId(), id, seenVersion);
    NetTemplateSettings settings =
        findSettings(manager, request, Set.of(template.getNetTypeId()), template.usedBandIds());
    template.changeNames(request.name().strip(), request.defaultNetName().strip());
    template.changeSettings(settings);
    adminActionService.recordIfImpersonated(ImpersonatedChange.NET_TEMPLATE_CHANGED, id);
    return toResponse(netTemplateRepository.saveAndFlush(template));
  }

  void deleteNetTemplate(UUID groupId, UUID id, long seenVersion) {
    findNetTemplate(groupId, id, seenVersion).markDeleted();
    adminActionService.recordIfImpersonated(ImpersonatedChange.NET_TEMPLATE_DELETED, id);
  }

  private NetTemplate findNetTemplate(UUID groupId, UUID id, long seenVersion) {
    NetTemplate template =
        netTemplateRepository
            .findActiveOfGroupById(groupId, id)
            .orElseThrow(() -> new NotFoundException("This Net Template doesn't exist any more."));
    GroupVersions.requireUnchanged(template.getVersion(), seenVersion);
    return template;
  }

  private NetTemplateSettings findSettings(
      ActingManager manager,
      NetTemplateRequest request,
      Set<UUID> presentNetType,
      Set<UUID> presentBands) {
    requireRollCall(manager.groupId(), request.rollCallId());
    List<ChosenOrTypedRequest> choices =
        Stream.concat(
                request.bands().stream(),
                request.frequencies().stream().map(NetTemplateFrequencyRequest::band))
            .toList();
    Map<ChosenOrTypedRequest, UUID> bandIds =
        netChoiceService.findBands(manager, choices, presentBands);
    return new NetTemplateSettings(
        netChoiceService.findNetType(manager, request.netType(), presentNetType),
        request.rollCallId(),
        request.bands().stream().map(bandIds::get).distinct().toList(),
        request.frequencies().stream()
            .map(frequency -> toBandFrequency(bandIds.get(frequency.band()), frequency))
            .toList());
  }

  /** A3.4 AC9: the same answer for one of another Group and for one that is deleted. */
  private void requireRollCall(UUID groupId, UUID rollCallId) {
    if (rollCallId != null
        && rollCallRepository.findActiveOfGroupById(groupId, rollCallId).isEmpty()) {
      throw new BusinessRuleException(
          "ROLL_CALL_UNKNOWN", "This Roll Call can't be chosen any more. Choose another one.");
    }
  }

  private static BandFrequency toBandFrequency(UUID bandId, NetTemplateFrequencyRequest request) {
    return new BandFrequency(
        bandId, request.frequency().strip(), Texts.stripToNull(request.backupFrequency()));
  }

  private NetTemplateResponse toResponse(NetTemplate template) {
    return toResponses(List.of(template)).getFirst();
  }

  private List<NetTemplateResponse> toResponses(List<NetTemplate> templates) {
    Map<UUID, NetType> netTypes =
        findById(netTypeRepository, templates.stream().map(NetTemplate::getNetTypeId));
    Map<UUID, Band> bands =
        findById(bandRepository, templates.stream().flatMap(used -> used.usedBandIds().stream()));
    return templates.stream()
        .map(template ->
            netTemplateMapper.toResponse(template, netTypes.get(template.getNetTypeId()), bands))
        .toList();
  }

  private static <T extends DefaultOrCustomEntry> Map<UUID, T> findById(
      JpaRepository<T, UUID> repository, Stream<UUID> ids) {
    return repository.findAllById(ids.collect(Collectors.toSet())).stream()
        .collect(Collectors.toMap(DefaultOrCustomEntry::getId, Function.identity()));
  }
}
