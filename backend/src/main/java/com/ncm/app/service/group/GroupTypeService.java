package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.group.GroupTypeRepository;
import com.ncm.app.dto.ChosenOrTypedRequest;
import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.exception.BusinessRuleException;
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
    return groupTypeRepository.findOrAddByName(user.id(), name);
  }

  /**
   * The Group Type that a User chose or typed for a Group that has one. That one can stay, also if
   * it is the custom one of another manager or can't be chosen any more. Typing its name keeps it.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  GroupType changeGroupType(AccountName user, UUID currentId, ChosenOrTypedRequest choice) {
    if (choice.id() != null) {
      return chooseGroupType(
          currentId, choice.id(), groupTypeRepository.findActiveForUser(user.id()));
    }
    GroupType current = getGroupType(currentId);
    String name = choice.name().strip();
    return current.getName().equalsIgnoreCase(name) ? current : findOrAddGroupType(user, name);
  }

  /**
   * The one that the Group has, or a default one. An Admin can't type one, because it would belong
   * to the User who typed it (spec A3.7 §6).
   */
  @Transactional(propagation = Propagation.MANDATORY)
  GroupType changeToDefaultGroupType(UUID currentId, UUID chosenId) {
    return chooseGroupType(currentId, chosenId, groupTypeRepository.findActiveDefaults());
  }

  private GroupType chooseGroupType(UUID currentId, UUID chosenId, List<GroupType> choosable) {
    if (chosenId.equals(currentId)) {
      return getGroupType(currentId);
    }
    return choosable.stream()
        .filter(groupType -> groupType.getId().equals(chosenId))
        .findFirst()
        .orElseThrow(() ->
            new BusinessRuleException(
                "GROUP_TYPE_UNKNOWN",
                "This Group Type can't be chosen any more. Choose another one."));
  }

  /** The type of a Group. Also a deleted one, which stays where it is used. */
  @Transactional(propagation = Propagation.MANDATORY)
  GroupType getGroupType(UUID id) {
    return groupTypeRepository.findById(id).orElseThrow();
  }
}
