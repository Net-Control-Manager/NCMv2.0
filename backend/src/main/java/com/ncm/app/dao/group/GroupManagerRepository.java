package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupManager;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupManagerRepository extends JpaRepository<GroupManager, UUID> {

  /** Also for an account or a Group that is blocked or deleted now. */
  boolean existsByGroupIdAndUserId(UUID groupId, UUID userId);

  /**
   * Whether this User manages this Group now. Never for a deleted Group, or a suspended or deleted
   * User.
   */
  @Query(
      """
      SELECT count(manager) > 0 FROM GroupManager manager
      JOIN NcmGroup grp ON grp.id = manager.groupId
      JOIN UserAccount user ON user.id = manager.userId
      WHERE manager.groupId = :groupId AND manager.userId = :userId
        AND NOT grp.isDeleted AND NOT user.isSuspended AND NOT user.isDeleted
      """)
  boolean isActiveManager(@Param("groupId") UUID groupId, @Param("userId") UUID userId);
}
