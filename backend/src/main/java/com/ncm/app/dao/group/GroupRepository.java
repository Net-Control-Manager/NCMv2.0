package com.ncm.app.dao.group;

import com.ncm.app.model.group.Group;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupRepository extends JpaRepository<Group, UUID> {

  @Query("SELECT grp FROM NcmGroup grp WHERE grp.id = :id AND NOT grp.isDeleted")
  Optional<Group> findActiveById(@Param("id") UUID id);

  /** Whoever else locks this Group waits until this transaction ends. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT grp FROM NcmGroup grp WHERE grp.id = :id AND NOT grp.isDeleted")
  Optional<Group> lockActiveGroup(@Param("id") UUID id);

  /** Like {@link #lockActiveGroup}, also for a deleted one. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT grp FROM NcmGroup grp WHERE grp.id = :id")
  Optional<Group> lockActiveOrDeletedGroup(@Param("id") UUID id);

  /** Sorted by name. */
  @Query(
      """
      SELECT grp FROM NcmGroup grp JOIN GroupManager manager ON manager.groupId = grp.id
      WHERE manager.userId = :userId AND NOT grp.isDeleted
      ORDER BY lower(grp.name), grp.id
      """)
  List<Group> findActiveOfManager(@Param("userId") UUID userId);
}
