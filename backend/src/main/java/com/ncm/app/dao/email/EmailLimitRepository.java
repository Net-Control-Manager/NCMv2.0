package com.ncm.app.dao.email;

import java.sql.Timestamp;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class EmailLimitRepository {

  // One statement, so requests sent at the same time can't all pass before the first is counted.
  private static final String COUNT_EMAIL =
      """
      INSERT INTO email_limit AS earlier (limit_key, sent_at)
      VALUES (:key, ARRAY[CAST(:sentAt AS timestamptz)])
      ON CONFLICT (limit_key) DO UPDATE
        SET sent_at =
          ARRAY(SELECT time FROM unnest(earlier.sent_at) AS time WHERE time > :countedSince)
          || EXCLUDED.sent_at
        WHERE :maxEmails >
          (SELECT count(*) FROM unnest(earlier.sent_at) AS time WHERE time > :countedSince)
      """;

  // Removes one entry only, because two emails can have the same time.
  private static final String REMOVE_EMAIL =
      """
      UPDATE email_limit
      SET sent_at = sent_at[:array_position(sent_at, ?) - 1]
        || sent_at[array_position(sent_at, ?) + 1:]
      WHERE limit_key = ? AND ? = ANY (sent_at)
      """;

  private final JdbcClient jdbcClient;

  /** Returns false, and counts nothing, if the maximum was already sent since that time. */
  public boolean countEmail(String key, int maxEmails, Instant sentAt, Instant countedSince) {
    return jdbcClient
            .sql(COUNT_EMAIL)
            .param("key", key)
            .param("maxEmails", maxEmails)
            .param("sentAt", Timestamp.from(sentAt))
            .param("countedSince", Timestamp.from(countedSince))
            .update()
        == 1;
  }

  public void removeEmail(String key, Instant sentAt) {
    Timestamp time = Timestamp.from(sentAt);
    jdbcClient.sql(REMOVE_EMAIL).param(time).param(time).param(key).param(time).update();
  }

  public void deleteWithoutEmailsSince(Instant countedSince) {
    jdbcClient
        .sql("DELETE FROM email_limit WHERE NOT (? < ANY (sent_at))")
        .param(Timestamp.from(countedSince))
        .update();
  }
}
