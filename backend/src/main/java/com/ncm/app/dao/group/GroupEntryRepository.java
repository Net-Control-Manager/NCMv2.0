package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

/** For everything that a Group saves for its nets. */
@NoRepositoryBean
public interface GroupEntryRepository<T extends GroupEntry> extends JpaRepository<T, UUID> {

  /** Sorted by name. */
  @Query(
      """
      SELECT entry FROM #{#entityName} entry
      WHERE entry.groupId = :groupId AND NOT entry.isDeleted
      ORDER BY lower(entry.name), entry.id
      """)
  List<T> findActiveOfGroup(@Param("groupId") UUID groupId);

  /** Only if it belongs to this Group. */
  @Query(
      """
      SELECT entry FROM #{#entityName} entry
      WHERE entry.id = :id AND entry.groupId = :groupId AND NOT entry.isDeleted
      """)
  Optional<T> findActiveOfGroupById(@Param("groupId") UUID groupId, @Param("id") UUID id);

  /** Without the deleted ones. */
  @Query(
      """
      SELECT count(entry) FROM #{#entityName} entry
      WHERE entry.groupId = :groupId AND NOT entry.isDeleted
      """)
  long countActiveOfGroup(@Param("groupId") UUID groupId);
}
