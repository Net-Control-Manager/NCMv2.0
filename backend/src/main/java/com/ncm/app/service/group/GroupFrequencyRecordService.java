package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupFrequencyRepository;
import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dto.group.ChangeGroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.SeenGroupFrequency;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.group.GroupFrequency;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.net.BandFrequency;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.Texts;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored frequencies of Groups. Doesn't check who is calling: the services that use it do. They
 * also lock the Group before a change, so that two at the same time can't contradict each other.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class GroupFrequencyRecordService {

  private static final int MAX_FREQUENCIES = 50;

  private final GroupFrequencyRepository groupFrequencyRepository;
  private final BandRepository bandRepository;
  private final GroupMapper groupMapper;
  private final AdminActionService adminActionService;

  /**
   * For a Group that has none yet. Keeps their order. Only Bands that this User can choose, because
   * the custom ones of others are private.
   */
  List<GroupFrequencyResponse> addFrequencies(
      UUID groupId, AccountName user, List<GroupFrequencyRequest> requests) {
    Map<UUID, String> bandNames = bandNamesFor(groupId, user);
    List<GroupFrequencyResponse> added = new ArrayList<>();
    for (GroupFrequencyRequest request : requests) {
      String bandName = requireBand(bandNames, request.bandId());
      GroupFrequency frequency =
          new GroupFrequency(
              groupId,
              toBandFrequency(request.bandId(), request.frequency(), request.backupFrequency()),
              added.size());
      added.add(groupMapper.toFrequency(groupFrequencyRepository.save(frequency), bandName));
    }
    return added;
  }

  /** Puts it at the end. */
  GroupFrequencyResponse addFrequency(
      UUID groupId, AccountName user, GroupFrequencyRequest request) {
    List<GroupFrequency> present = groupFrequencyRepository.findByGroupIdOrderByPosition(groupId);
    if (present.size() >= MAX_FREQUENCIES) {
      throw new BusinessRuleException(
          "TOO_MANY_FREQUENCIES",
          "A Group can have at most %d frequencies.".formatted(MAX_FREQUENCIES));
    }
    String bandName = requireBand(bandNamesFor(groupId, user), request.bandId());
    BandFrequency frequency =
        toBandFrequency(request.bandId(), request.frequency(), request.backupFrequency());
    int position = present.isEmpty() ? 0 : present.getLast().getPosition() + 1;
    recordChange(groupId);
    return groupMapper.toFrequency(
        groupFrequencyRepository.save(new GroupFrequency(groupId, frequency, position)), bandName);
  }

  /** A3.3 AC6. Its Band can stay, also if it can't be chosen any more. */
  GroupFrequencyResponse changeFrequency(
      UUID groupId, AccountName user, UUID id, ChangeGroupFrequencyRequest request) {
    GroupFrequency saved = findFrequency(groupId, id, request.version());
    String bandName =
        request.bandId().equals(saved.getFrequency().bandId())
            ? bandRepository.findById(request.bandId()).orElseThrow().getName()
            : requireBand(bandNamesFor(groupId, user), request.bandId());
    saved.changeFrequency(
        toBandFrequency(request.bandId(), request.frequency(), request.backupFrequency()));
    recordChange(groupId);
    return groupMapper.toFrequency(groupFrequencyRepository.saveAndFlush(saved), bandName);
  }

  void removeFrequency(UUID groupId, UUID id, long seenVersion) {
    groupFrequencyRepository.delete(findFrequency(groupId, id, seenVersion));
    recordChange(groupId);
  }

  /**
   * A3.3 AC6: refused if the User didn't see all of them as they are now. Whatever moves gets a new
   * version, so of two orders at the same time only one is saved.
   */
  List<GroupFrequencyResponse> reorderFrequencies(UUID groupId, List<SeenGroupFrequency> order) {
    Map<SeenGroupFrequency, GroupFrequency> present =
        groupFrequencyRepository.findByGroupIdOrderByPosition(groupId).stream()
            .collect(
                Collectors.toMap(
                    saved -> new SeenGroupFrequency(saved.getId(), saved.getVersion()),
                    Function.identity()));
    GroupVersions.requireUnchanged(present.keySet(), Set.copyOf(order));
    int position = 0;
    for (SeenGroupFrequency seen : new LinkedHashSet<>(order)) {
      present.get(seen).moveTo(position++);
    }
    groupFrequencyRepository.flush();
    recordChange(groupId);
    return findFrequencies(groupId);
  }

  /** In their order. Also with Bands of other managers, or ones that can't be chosen any more. */
  List<GroupFrequencyResponse> findFrequencies(UUID groupId) {
    List<GroupFrequency> frequencies =
        groupFrequencyRepository.findByGroupIdOrderByPosition(groupId);
    Map<UUID, String> bandNames =
        namesOf(
            bandRepository.findAllById(
                frequencies.stream().map(saved -> saved.getFrequency().bandId()).toList()));
    return frequencies.stream()
        .map(saved -> groupMapper.toFrequency(saved, bandNames.get(saved.getFrequency().bandId())))
        .toList();
  }

  private GroupFrequency findFrequency(UUID groupId, UUID id, long seenVersion) {
    GroupFrequency saved =
        groupFrequencyRepository
            .findByIdAndGroupId(id, groupId)
            .orElseThrow(() -> new NotFoundException("This frequency doesn't exist any more."));
    GroupVersions.requireUnchanged(saved.getVersion(), seenVersion);
    return saved;
  }

  private void recordChange(UUID groupId) {
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_FREQUENCIES_CHANGED, groupId);
  }

  /** The Bands that this User can choose for this Group. */
  private Map<UUID, String> bandNamesFor(UUID groupId, AccountName user) {
    return namesOf(bandRepository.findActiveForGroup(groupId, user.id()));
  }

  private static String requireBand(Map<UUID, String> bandNames, UUID bandId) {
    return Optional.ofNullable(bandNames.get(bandId))
        .orElseThrow(GroupFrequencyRecordService::bandUnknown);
  }

  private static Map<UUID, String> namesOf(List<Band> bands) {
    return bands.stream().collect(Collectors.toMap(Band::getId, Band::getName));
  }

  private static BandFrequency toBandFrequency(
      UUID bandId, String frequency, String backupFrequency) {
    return new BandFrequency(bandId, frequency.strip(), Texts.stripToNull(backupFrequency));
  }

  private static BusinessRuleException bandUnknown() {
    return new BusinessRuleException(
        "BAND_UNKNOWN", "One of the Bands can't be chosen any more. Choose another one.");
  }
}
