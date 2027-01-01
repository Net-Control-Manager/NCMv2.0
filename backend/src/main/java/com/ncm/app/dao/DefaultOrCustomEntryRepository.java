package com.ncm.app.dao;

import com.ncm.app.model.DefaultOrCustomEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

/** For Group Types, Net Types and Bands, which all work the same way. */
@NoRepositoryBean
public interface DefaultOrCustomEntryRepository<T extends DefaultOrCustomEntry>
    extends JpaRepository<T, UUID> {

  /**
   * What this User can choose: first their own entries by name, then the default ones in order.
   * Without a default one that has the name of an own one, which an Admin may add later (spec A3.7
   * AC5). {@link #findActiveByName} takes the own one too.
   */
  @Query(
      """
      SELECT entry FROM #{#entityName} entry
      WHERE (entry.isDefault OR entry.ownerId = :userId) AND NOT entry.isDeleted
        AND NOT (entry.isDefault AND EXISTS (
          SELECT own.id FROM #{#entityName} own
          WHERE own.ownerId = :userId AND NOT own.isDeleted
            AND lower(own.name) = lower(entry.name)))
      ORDER BY entry.position NULLS FIRST, lower(entry.name)
      """)
  List<T> findActiveForUser(@Param("userId") UUID userId);

  /** The one with this name that this User can choose, ignoring capitals. Their own comes first. */
  @Query(
      """
      SELECT entry FROM #{#entityName} entry
      WHERE (entry.isDefault OR entry.ownerId = :userId) AND NOT entry.isDeleted
        AND lower(entry.name) = lower(:name)
      ORDER BY entry.position NULLS FIRST
      LIMIT 1
      """)
  Optional<T> findActiveByName(@Param("userId") UUID userId, @Param("name") String name);

  /**
   * Saves a custom entry, unless this User has one with the same name. Waits for a request that
   * saves the same one at the same time, so afterwards there is always exactly one.
   */
  void insertCustomIfNew(String name, UUID ownerId);

  /** The one that {@link #findActiveByName} finds, or a new custom one of this User. */
  default T findOrAddByName(UUID userId, String name) {
    return findActiveByName(userId, name)
        .orElseGet(() -> {
          insertCustomIfNew(name, userId);
          return findActiveByName(userId, name).orElseThrow();
        });
  }

  /** In their order. */
  @Query(
      """
      SELECT entry FROM #{#entityName} entry
      WHERE entry.isDefault AND NOT entry.isDeleted
      ORDER BY entry.position
      """)
  List<T> findActiveDefaults();

  /** Also of deleted entries, which keep theirs. 0 without any. */
  @Query("SELECT coalesce(max(entry.position), 0) FROM #{#entityName} entry")
  int findLastPosition();

  /**
   * Makes other requests that change the default entries of this list wait until this transaction
   * ends. The first number is only for this lock.
   *
   * @param list another text for each of the three lists
   */
  @Query(
      value = "SELECT count(*) FROM pg_advisory_xact_lock(2006, hashtext(:list))",
      nativeQuery = true)
  long lockDefaults(@Param("list") String list);

  long countByOwnerId(UUID ownerId);

  /**
   * Makes other requests that save custom entries of this User wait until this transaction ends, so
   * that all of them are counted. The first number is only for this lock.
   */
  @Query(
      value = "SELECT count(*) FROM pg_advisory_xact_lock(2005, hashtext(CAST(:userId AS text)))",
      nativeQuery = true)
  long lockCustomEntriesOf(@Param("userId") UUID userId);
}
