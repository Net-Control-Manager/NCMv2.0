package com.ncm.app.dao.systemstatus;

import com.ncm.app.model.systemstatus.SystemError;
import com.ncm.app.model.systemstatus.SystemErrorOccurrence;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Every change is one statement, so nothing is lost if two happen at the same moment. */
public interface SystemErrorRepository extends JpaRepository<SystemError, Long> {

  /** A new error, or one more time of a known one. That one is then open again. */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO system_error AS known (kind, subject, detail, first_at, last_at)
          VALUES (:#{#occurrence.kind}, :#{#occurrence.subject}, :#{#occurrence.detail},
            :#{#occurrence.happenedAt}, :#{#occurrence.happenedAt})
          ON CONFLICT (kind, subject) DO UPDATE SET
            detail = excluded.detail,
            occurrences = known.occurrences + 1,
            last_at = excluded.last_at,
            solved_at = NULL
          """,
      nativeQuery = true)
  void addOccurrence(@Param("occurrence") SystemErrorOccurrence occurrence);

  /** Returns 0 if there is no such open error. */
  @Modifying
  @Query(
      "UPDATE SystemError error SET error.solvedAt = :now"
          + " WHERE error.id = :id AND error.solvedAt IS NULL")
  int markSolved(@Param("id") long id, @Param("now") Instant now);

  /**
   * Finds the text in the subject or the detail, ignoring case.
   *
   * @param kind null for all
   * @param isSolved null for both
   */
  @Query(
      """
      SELECT error FROM SystemError error
      WHERE (:kind IS NULL OR error.kind = :kind)
        AND (:isSolved IS NULL
          OR :isSolved = true AND error.solvedAt IS NOT NULL
          OR :isSolved = false AND error.solvedAt IS NULL)
        AND (locate(lower(:text), lower(error.subject)) > 0
          OR locate(lower(:text), lower(error.detail)) > 0)
      """)
  Page<SystemError> search(
      @Param("text") String text,
      @Param("kind") String kind,
      @Param("isSolved") Boolean isSolved,
      Pageable pageable);
}
