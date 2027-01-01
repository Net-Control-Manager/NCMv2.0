package com.ncm.app.dao;

import com.ncm.app.model.DefaultOrCustomEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

/** For Group Types, Net Types and Bands, which all work the same way. */
@NoRepositoryBean
public interface DefaultOrCustomEntryRepository<T extends DefaultOrCustomEntry>
    extends JpaRepository<T, UUID> {

  /** What this User can choose: first their own entries by name, then the default ones in order. */
  @Query(
      """
      SELECT entry FROM #{#entityName} entry
      WHERE (entry.isDefault OR entry.ownerId = :userId) AND NOT entry.isDeleted
      ORDER BY entry.position NULLS FIRST, lower(entry.name)
      """)
  List<T> findActiveForUser(@Param("userId") UUID userId);
}
