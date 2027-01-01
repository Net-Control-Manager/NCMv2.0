package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.group.GroupManagerRepository;
import com.ncm.app.dao.group.GroupRepository;
import com.ncm.app.exception.NotFoundException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Who may see and change a Group. Everything that a User does with one starts here. */
@Service
@RequiredArgsConstructor
public class GroupAccessService {

  private final GroupRepository groupRepository;
  private final GroupManagerRepository groupManagerRepository;

  /**
   * AC5: refuses everyone but the managers, and never tells them whether the Group exists. Visitors
   * without a User account are refused before that, whether or not it exists.
   */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public void requireManager(UUID groupId) {
    if (!groupManagerRepository.isActiveManager(
        groupId, AccountSessions.requireCurrentAccount().id())) {
      throw groupNotFound();
    }
  }

  /**
   * Starts every change of a Group. Until its transaction ends, all other changes of this Group
   * wait. Checks the manager before the lock, so that nobody else can hold a Group up, and again
   * after it, because another manager may have removed them meanwhile (spec A3.3 AC5).
   */
  @PreAuthorize("@accessRules.user()")
  @Transactional(propagation = Propagation.MANDATORY)
  public void lockAsManager(UUID groupId) {
    requireManager(groupId);
    groupRepository.lockActiveGroup(groupId).orElseThrow(GroupAccessService::groupNotFound);
    requireManager(groupId);
  }

  static NotFoundException groupNotFound() {
    return new NotFoundException("This Group doesn't exist.");
  }
}
