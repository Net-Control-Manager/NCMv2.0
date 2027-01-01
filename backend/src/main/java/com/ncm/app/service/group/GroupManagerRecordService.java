package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupManagerInvitationRepository;
import com.ncm.app.dao.group.GroupManagerRepository;
import com.ncm.app.dao.group.GroupRepository;
import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.group.GroupManager;
import com.ncm.app.model.group.GroupManagerInvitation;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.EmailAddresses;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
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
  private final GroupMapper groupMapper;
  private final AdminActionService adminActionService;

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
    groupManagerRepository.save(new GroupManager(groupId, user.id(), addedBy.id()));
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_MANAGER_ADDED, groupId);
  }

  /** A3.2 AC10: does the same whether or not the address has an account. */
  @Transactional
  void saveInvitation(UUID groupId, String email, AccountName invitedBy) {
    lockGroup(groupId);
    groupManagerInvitationRepository.saveInvitation(
        groupId,
        EmailAddresses.normalize(email),
        invitedBy.id(),
        Instant.now().plus(INVITATION_LIFETIME));
    adminActionService.recordIfImpersonated(ImpersonatedChange.GROUP_MANAGER_INVITED, groupId);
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
    if (groupManagerInvitationRepository.deleteInvitation(invitationId) == 0) {
      throw invitationNotFound();
    }
    return invitation;
  }

  private void lockGroup(UUID groupId) {
    groupRepository.lockActiveGroup(groupId).orElseThrow(GroupAccessService::groupNotFound);
  }

  private static NotFoundException invitationNotFound() {
    return new NotFoundException("This invitation doesn't exist any more.");
  }
}
