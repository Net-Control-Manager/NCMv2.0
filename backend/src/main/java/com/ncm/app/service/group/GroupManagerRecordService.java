package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupManagerInvitationRepository;
import com.ncm.app.dao.group.GroupManagerRepository;
import com.ncm.app.dao.group.GroupRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.dto.group.GroupManagerResponse;
import com.ncm.app.dto.group.ListedManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.model.group.GroupManager;
import com.ncm.app.model.group.GroupManagerInvitation;
import com.ncm.app.model.group.ListedGroupManager;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.EmailAddresses;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored managers of Groups and their invitations. Doesn't check who is calling: the services
 * that use it do. Every change of the managers locks the Group first, so that two at the same time
 * can't contradict each other.
 */
@Service
@RequiredArgsConstructor
public class GroupManagerRecordService {

  /** Spec A3.2 §5.3. */
  private static final Duration INVITATION_LIFETIME = Duration.ofDays(7);

  private final GroupRepository groupRepository;
  private final GroupManagerRepository groupManagerRepository;
  private final GroupManagerInvitationRepository groupManagerInvitationRepository;
  private final StationRepository stationRepository;
  private final UserAccountService userAccountService;
  private final GroupMapper groupMapper;
  private final AdminActionService adminActionService;

  /** A3.3 §5.3. Deleted accounts are left out, and suspended ones look like the others. */
  @Transactional(readOnly = true)
  List<GroupManagerResponse> findManagers(UUID groupId, AccountName asking) {
    List<ListedGroupManager> managers = groupManagerRepository.findListed(groupId);
    Map<Long, Station> stations = findStationsOf(managers);
    return managers.stream().map(listed -> toResponse(listed, stations, asking)).toList();
  }

  /** A3.7 AC2: the same managers in the same order, with what only Admins may see of them. */
  @Transactional(readOnly = true)
  List<ListedManagerResponse> findManagersForAdmin(UUID groupId) {
    List<ListedGroupManager> managers = groupManagerRepository.findListed(groupId);
    Map<Long, Station> stations = findStationsOf(managers);
    return managers.stream()
        .map(listed ->
            groupMapper.toListedManager(
                listed.manager(), listed.user(), shownStationOf(listed.user(), stations)))
        .toList();
  }

  /** By their ID, in one query. */
  private Map<Long, Station> findStationsOf(List<ListedGroupManager> managers) {
    return stationRepository
        .findAllById(
            managers.stream().flatMap(listed -> listed.user().getStationIds().stream()).toList())
        .stream()
        .filter(station -> !station.isDeactivated())
        .collect(Collectors.toMap(Station::getId, Function.identity()));
  }

  private GroupManagerResponse toResponse(
      ListedGroupManager listed, Map<Long, Station> stations, AccountName asking) {
    UserAccount user = listed.user();
    Station station = shownStationOf(user, stations);
    String email = station == null ? user.getEmail() : null;
    return groupMapper.toManager(
        listed.manager(), station, email, user.getId().equals(asking.id()));
  }

  /** Null if they have none that is active. */
  private static Station shownStationOf(UserAccount user, Map<Long, Station> stations) {
    return user.getStationIdsByChoice().stream()
        .map(stations::get)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  @Transactional(readOnly = true)
  void requireNotManager(UUID groupId, AccountName user) {
    if (groupManagerRepository.existsByGroupIdAndUserId(groupId, user.id())) {
      throw new ConflictException("ALREADY_MANAGER", "This User already manages the Group.");
    }
  }

  /** A3.2 AC9. */
  @Transactional
  void addManager(UUID groupId, AccountName user, AccountName addedBy) {
    lockGroup(groupId);
    requireNotManager(groupId, user);
    groupManagerRepository.save(new GroupManager(groupId, user.id(), userIdOf(addedBy)));
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_MANAGER_ADDED, groupId);
  }

  /**
   * A3.3 AC5: never the last one who can manage the Group. Nobody comes back with an older
   * invitation, so the one to their address ends too. Returns who it was.
   */
  @Transactional
  AccountName removeManager(UUID groupId, UUID managerId) {
    lockGroup(groupId);
    GroupManager manager =
        groupManagerRepository
            .findByIdAndGroupId(managerId, groupId)
            .orElseThrow(
                () -> new NotFoundException("This User doesn't manage the Group any more."));
    requireAnotherActiveManager(groupId, manager.getUserId());
    groupManagerRepository.delete(manager);
    AccountName removed = new AccountName(AccountKind.USER, manager.getUserId());
    groupManagerInvitationRepository.endInvitation(groupId, userAccountService.getEmail(removed));
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_MANAGER_REMOVED, groupId);
    return removed;
  }

  private void requireAnotherActiveManager(UUID groupId, UUID userId) {
    boolean hasAnother =
        groupManagerRepository.findActiveUserIds(groupId).stream()
            .anyMatch(active -> !active.equals(userId));
    if (!hasAnother) {
      throw new BusinessRuleException(
          "LAST_MANAGER",
          "A Group needs at least one manager who can log in. Add another manager first.");
    }
  }

  /** A3.2 AC10: does the same whether or not the address has an account. */
  @Transactional
  void saveInvitation(UUID groupId, String email, AccountName invitedBy) {
    lockGroup(groupId);
    groupManagerInvitationRepository.saveInvitation(
        groupId,
        EmailAddresses.normalize(email),
        userIdOf(invitedBy),
        Instant.now().plus(INVITATION_LIFETIME));
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_MANAGER_INVITED, groupId);
  }

  /** A3.3 AC4. Says nothing about one that was ended, see {@link GroupManagerInvitation}. */
  @Transactional(readOnly = true)
  List<ManagerInvitationResponse> findInvitationsOfGroup(UUID groupId) {
    return groupManagerInvitationRepository
        .findByGroupIdAndExpiresAtAfterOrderByEmail(groupId, Instant.now())
        .stream()
        .map(groupMapper::toManagerInvitation)
        .toList();
  }

  /** A3.3 AC4. */
  @Transactional
  void withdrawInvitation(UUID groupId, UUID invitationId) {
    lockGroup(groupId);
    if (groupManagerInvitationRepository.deleteOfGroup(groupId, invitationId) == 0) {
      throw invitationNotFound();
    }
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_INVITATION_WITHDRAWN, groupId);
  }

  @Transactional(readOnly = true)
  List<GroupInvitationResponse> findInvitationsTo(String email) {
    return groupManagerInvitationRepository.findOpenOf(email, Instant.now()).stream()
        .map(groupMapper::toInvitation)
        .toList();
  }

  /** A3.2 AC11. Someone whose callsign was added meanwhile manages the Group already. */
  @Transactional
  void acceptInvitation(UUID invitationId, AccountName user, String email) {
    GroupManagerInvitation invitation = useInvitation(invitationId, email);
    UUID groupId = invitation.getGroupId();
    if (!groupManagerRepository.existsByGroupIdAndUserId(groupId, user.id())) {
      groupManagerRepository.save(
          new GroupManager(groupId, user.id(), invitation.getInvitedByUserId()));
    }
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_INVITATION_ACCEPTED, groupId);
  }

  /** A3.2 AC11. */
  @Transactional
  void declineInvitation(UUID invitationId, String email) {
    UUID groupId = useInvitation(invitationId, email).getGroupId();
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_INVITATION_DECLINED, groupId);
  }

  /** A3.2 §5.3: call this once a day. Ended invitations can't be accepted anyway. */
  @Transactional
  public void deleteExpiredInvitations() {
    groupManagerInvitationRepository.deleteExpired(Instant.now());
  }

  /** Works once, also if two requests come at the same time. */
  private GroupManagerInvitation useInvitation(UUID invitationId, String email) {
    GroupManagerInvitation invitation =
        groupManagerInvitationRepository
            .findOpen(invitationId, email, Instant.now())
            .orElseThrow(GroupManagerRecordService::invitationNotFound);
    lockGroup(invitation.getGroupId());
    if (groupManagerInvitationRepository.useInvitation(invitationId) == 0) {
      throw invitationNotFound();
    }
    return invitation;
  }

  /** Null for an Admin. The record of Admin actions then says who it was. */
  private static UUID userIdOf(AccountName account) {
    return account.kind() == AccountKind.USER ? account.id() : null;
  }

  private void lockGroup(UUID groupId) {
    groupRepository.lockActiveGroup(groupId).orElseThrow(GroupAccessService::groupNotFound);
  }

  private static NotFoundException invitationNotFound() {
    return new NotFoundException("This invitation doesn't exist any more.");
  }
}
