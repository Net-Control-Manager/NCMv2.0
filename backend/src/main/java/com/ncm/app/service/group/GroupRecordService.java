package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupLogoRepository;
import com.ncm.app.dao.group.GroupManagerInvitationRepository;
import com.ncm.app.dao.group.GroupManagerRepository;
import com.ncm.app.dao.group.GroupRepository;
import com.ncm.app.dto.group.ChangeGroupInformationRequest;
import com.ncm.app.dto.group.ChangeGroupNamesRequest;
import com.ncm.app.dto.group.CreateGroupRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupLogo;
import com.ncm.app.model.group.GroupManager;
import com.ncm.app.model.group.GroupType;
import com.ncm.app.model.group.ListedGroupLogo;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.Texts;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The stored Groups. Doesn't check who is calling: the services that use it do. */
@Service
@RequiredArgsConstructor
public class GroupRecordService {

  private final GroupRepository groupRepository;
  private final GroupManagerRepository groupManagerRepository;
  private final GroupManagerInvitationRepository groupManagerInvitationRepository;
  private final GroupLogoRepository groupLogoRepository;
  private final GroupTypeService groupTypeService;
  private final GroupFrequencyRecordService groupFrequencyRecordService;
  private final GroupMapper groupMapper;
  private final AdminActionService adminActionService;

  @Transactional(readOnly = true)
  List<GroupSummaryResponse> findGroupsOf(AccountName manager) {
    List<Group> groups = groupRepository.findActiveOfManager(manager.id());
    Map<UUID, UUID> logoVersions =
        groupLogoRepository.findLogosOf(groups.stream().map(Group::getId).toList()).stream()
            .collect(Collectors.toMap(ListedGroupLogo::groupId, ListedGroupLogo::version));
    return groups.stream()
        .map(group -> groupMapper.toSummary(group, logoVersions.get(group.getId())))
        .toList();
  }

  /** AC3: with all its information, and with this User as its first manager. */
  @Transactional
  GroupResponse createGroup(AccountName user, CreateGroupRequest request) {
    GroupType type = groupTypeService.findOrAddGroupType(user, request.groupType().strip());
    Group group = new Group(request.name().strip(), type.getId(), request.callsign().strip());
    group.describe(Texts.stripToNull(request.website()), Texts.stripToNull(request.description()));
    groupRepository.save(group);
    groupManagerRepository.save(new GroupManager(group.getId(), user.id(), user.id()));
    List<GroupFrequencyResponse> frequencies =
        groupFrequencyRecordService.addFrequencies(group.getId(), user, request.frequencies());
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_CREATED, group.getId());
    return groupMapper.toResponse(group, type.getName(), frequencies, null);
  }

  @Transactional(readOnly = true)
  GroupResponse getGroup(UUID groupId) {
    Group group =
        groupRepository.findActiveById(groupId).orElseThrow(GroupAccessService::groupNotFound);
    return toResponse(group, groupTypeService.getGroupType(group.getGroupTypeId()));
  }

  /** A3.7 AC4: only for Admins. */
  @Transactional(readOnly = true)
  GroupResponse getActiveOrDeletedGroup(UUID groupId) {
    Group group = groupRepository.findById(groupId).orElseThrow(GroupAccessService::groupNotFound);
    return toResponse(group, groupTypeService.getGroupType(group.getGroupTypeId()));
  }

  /** Like {@link #getActiveOrDeletedGroup}, for what belongs to the Group. */
  @Transactional(readOnly = true)
  void requireActiveOrDeletedGroup(UUID groupId) {
    if (!groupRepository.existsById(groupId)) {
      throw GroupAccessService.groupNotFound();
    }
  }

  /** A3.3 AC2, AC6. */
  @Transactional
  GroupResponse changeInformation(
      UUID groupId, AccountName user, ChangeGroupInformationRequest request) {
    Group group = lockUnchangedGroup(groupId, request.version());
    GroupType type =
        groupTypeService.changeGroupType(user, group.getGroupTypeId(), request.groupType());
    group.changeInformation(request.name().strip(), type.getId(), request.callsign().strip());
    group.describe(Texts.stripToNull(request.website()), Texts.stripToNull(request.description()));
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_INFORMATION_CHANGED, groupId);
    return toResponse(groupRepository.saveAndFlush(group), type);
  }

  /** A3.7 AC2, AC3: leaves the website and the description as they are. */
  @Transactional
  GroupResponse changeNames(UUID groupId, ChangeGroupNamesRequest request) {
    Group group = lockUnchangedGroup(groupId, request.version());
    GroupType type =
        groupTypeService.changeToDefaultGroupType(group.getGroupTypeId(), request.groupTypeId());
    group.changeInformation(request.name().strip(), type.getId(), request.callsign().strip());
    return toResponse(groupRepository.saveAndFlush(group), type);
  }

  private Group lockUnchangedGroup(UUID groupId, long seenVersion) {
    Group group = lockGroup(groupId);
    GroupVersions.requireUnchanged(group.getVersion(), seenVersion);
    return group;
  }

  /**
   * A3.7 AC4: with everything that it had but its invitations. Returns whether it was deleted,
   * because another Admin may have restored it meanwhile.
   */
  @Transactional
  boolean restoreGroup(UUID groupId) {
    Group group =
        groupRepository
            .lockActiveOrDeletedGroup(groupId)
            .orElseThrow(GroupAccessService::groupNotFound);
    boolean wasDeleted = group.isDeleted();
    group.restore();
    return wasDeleted;
  }

  /**
   * A3.3 AC7: nothing is erased but the invitations, which don't come back if an Admin restores the
   * Group. Returns the other active managers.
   */
  @Transactional
  List<AccountName> markDeleted(UUID groupId, AccountName deletedBy) {
    Group group = lockGroup(groupId);
    List<AccountName> others =
        groupManagerRepository.findActiveUserIds(groupId).stream()
            .filter(userId -> !userId.equals(deletedBy.id()))
            .map(userId -> new AccountName(AccountKind.USER, userId))
            .toList();
    groupManagerInvitationRepository.deleteAllOfGroup(groupId);
    group.markDeleted();
    return others;
  }

  /**
   * A3.2 AC7. Expects what {@code GroupLogoImages} made, and never an uploaded file. The same
   * picture again changes nothing, so someone who got no answer can send it once more.
   *
   * @param seenVersion of the logo that it replaces, or null if there was none (A3.3 AC6)
   */
  @Transactional
  void saveLogo(UUID groupId, byte[] logo, UUID seenVersion) {
    lockGroup(groupId);
    Optional<GroupLogo> current = groupLogoRepository.findById(groupId);
    if (current.filter(saved -> Arrays.equals(saved.getImage(), logo)).isPresent()) {
      return;
    }
    GroupVersions.requireUnchanged(current.map(GroupLogo::getVersion).orElse(null), seenVersion);
    groupLogoRepository.saveLogo(groupId, logo);
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_LOGO_CHANGED, groupId);
  }

  /** A3.3 AC2, AC6. */
  @Transactional
  void removeLogo(UUID groupId, UUID seenVersion) {
    lockGroup(groupId);
    GroupVersions.requireUnchanged(
        groupLogoRepository.findVersion(groupId).orElse(null), seenVersion);
    groupLogoRepository.deleteById(groupId);
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_LOGO_REMOVED, groupId);
  }

  @Transactional(readOnly = true)
  byte[] getLogo(UUID groupId) {
    return groupLogoRepository
        .findById(groupId)
        .map(GroupLogo::getImage)
        .orElseThrow(() -> new NotFoundException("This Group has no logo."));
  }

  /** All other changes of this Group wait until the transaction ends. */
  @Transactional(propagation = Propagation.MANDATORY)
  Group lockGroup(UUID groupId) {
    return groupRepository.lockActiveGroup(groupId).orElseThrow(GroupAccessService::groupNotFound);
  }

  private GroupResponse toResponse(Group group, GroupType type) {
    return groupMapper.toResponse(
        group,
        type.getName(),
        groupFrequencyRecordService.findFrequencies(group.getId()),
        groupLogoRepository.findVersion(group.getId()).orElse(null));
  }
}
