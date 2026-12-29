package com.ncm.app.dao.systemstatus;

import com.ncm.app.model.systemstatus.SystemLogEntry;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SystemLogRepository extends JpaRepository<SystemLogEntry, Long> {

  /**
   * Finds the text in the source or the text of a line, ignoring case.
   *
   * @param level null for all
   */
  @Query(
      """
      SELECT line FROM SystemLogEntry line
      WHERE (:level IS NULL OR line.level = :level)
        AND (locate(lower(:text), lower(line.source)) > 0
          OR locate(lower(:text), lower(line.text)) > 0)
      """)
  Page<SystemLogEntry> search(
      @Param("text") String text, @Param("level") String level, Pageable pageable);

  @Modifying
  @Query("DELETE FROM SystemLogEntry line WHERE line.loggedAt < :loggedBefore")
  int deleteLoggedBefore(@Param("loggedBefore") Instant loggedBefore);
}
