package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.group.GroupTypeRepository;
import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.model.group.GroupType;
import com.ncm.app.service.DefaultOrCustomEntryMapper;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The Group Types that a User can choose, and the ones they type themselves. */
@Service
@RequiredArgsConstructor
public class GroupTypeService {

  private final GroupTypeRepository groupTypeRepository;
  private final DefaultOrCustomEntryMapper defaultOrCustomEntryMapper;

  /** A3.2 AC5: the User's own ones first, then the default ones. */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public List<DefaultOrCustomEntryResponse> findGroupTypes() {
    return defaultOrCustomEntryMapper.toResponses(
        groupTypeRepository.findActiveForUser(AccountSessions.requireCurrentAccount().id()));
  }

  /**
   * A3.2 AC5: the chosen Group Type, or a new one of this User if none has this name. Doesn't check
   * who is calling. Belongs to the change that uses it, so a refused change leaves none behind.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  GroupType findOrAddGroupType(AccountName user, String name) {
    return groupTypeRepository
        .findActiveByName(user.id(), name)
        .orElseGet(() -> addGroupType(user, name));
  }

  /**
   * Like {@link #findOrAddGroupType}, for a Group that has a type. An unchanged name keeps it, also
   * if it is the custom one of another manager or can't be chosen any more.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  GroupType changeGroupType(AccountName user, UUID currentId, String name) {
    GroupType current = getGroupType(currentId);
    return current.getName().equalsIgnoreCase(name) ? current : findOrAddGroupType(user, name);
  }

  /** The type of a Group. Also a deleted one, which stays where it is used. */
  @Transactional(propagation = Propagation.MANDATORY)
  GroupType getGroupType(UUID id) {
    return groupTypeRepository.findById(id).orElseThrow();
  }

  private GroupType addGroupType(AccountName user, String name) {
    groupTypeRepository.insertCustomIfNew(name, user.id());
    return groupTypeRepository.findActiveByName(user.id(), name).orElseThrow();
  }
}
