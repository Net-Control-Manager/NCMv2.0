package com.ncm.app.dao.email;

import com.ncm.app.model.email.EmailLog;
import com.ncm.app.model.email.EmailLogFilter;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {

  // Every filter is optional (null = any). The casts tell Postgres the type of each null.
  String SEARCH_FILTERS =
      """
      FROM email_log l
      WHERE (CAST(:#{#filter.status} AS text) IS NULL
             OR l.status = CAST(:#{#filter.status} AS text))
        AND (CAST(:#{#filter.templateKey} AS text) IS NULL
             OR l.template_key = CAST(:#{#filter.templateKey} AS text))
        AND (CAST(:#{#filter.bulkBatchId} AS uuid) IS NULL
             OR l.bulk_batch_id = CAST(:#{#filter.bulkBatchId} AS uuid))
        AND (CAST(:#{#filter.createdFrom} AS timestamptz) IS NULL
             OR l.created_at >= CAST(:#{#filter.createdFrom} AS timestamptz))
        AND (CAST(:#{#filter.createdUntil} AS timestamptz) IS NULL
             OR l.created_at < CAST(:#{#filter.createdUntil} AS timestamptz))
        AND (CAST(:#{#filter.recipient} AS text) IS NULL OR EXISTS (
             SELECT 1 FROM unnest(l.to_addresses || l.cc_addresses || l.bcc_addresses) AS address
             WHERE lower(address) = lower(CAST(:#{#filter.recipient} AS text))))
        AND (CAST(:#{#filter.text} AS text) IS NULL
             OR position(lower(CAST(:#{#filter.text} AS text)) IN lower(concat_ws(' ',
                l.subject, l.template_key,
                array_to_string(l.to_addresses || l.cc_addresses || l.bcc_addresses, ' ')))) > 0)
      """;

  /** A recipient matches To, Cc or Bcc, ignoring case. */
  @Query(
      value = "SELECT l.* " + SEARCH_FILTERS,
      countQuery = "SELECT count(*) " + SEARCH_FILTERS,
      nativeQuery = true)
  Page<EmailLog> searchEmailLogs(@Param("filter") EmailLogFilter filter, Pageable pageable);

  /** Deletes the logs and, through Hibernate, their attachment rows. */
  @Modifying
  @Query("DELETE FROM EmailLog l WHERE l.createdAt < :createdBefore")
  int deleteCreatedBefore(@Param("createdBefore") Instant createdBefore);
}
