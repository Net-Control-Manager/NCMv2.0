package com.ncm.app.dao.login;

import java.sql.Timestamp;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LoginAttemptRepository {

  // One statement, so guesses sent at the same time can't all pass before the first is counted.
  private static final String COUNT_ATTEMPT =
      """
      INSERT INTO login_attempt AS earlier (attempt_key, attempts, expires_at)
      VALUES (:key, 1, :expiresAt)
      ON CONFLICT (attempt_key) DO UPDATE
        SET attempts = CASE WHEN earlier.expires_at <= :now THEN 1 ELSE earlier.attempts + 1 END,
            expires_at = EXCLUDED.expires_at
        WHERE earlier.attempts < :maxAttempts OR earlier.expires_at <= :now
      """;

  private final JdbcClient jdbcClient;

  /** Returns false, and counts nothing, if the maximum is already reached and hasn't expired. */
  public boolean countAttempt(String key, int maxAttempts, Instant now, Instant expiresAt) {
    return jdbcClient
            .sql(COUNT_ATTEMPT)
            .param("key", key)
            .param("maxAttempts", maxAttempts)
            .param("now", Timestamp.from(now))
            .param("expiresAt", Timestamp.from(expiresAt))
            .update()
        == 1;
  }

  /** Leaves the other attempts and when they expire. */
  public void takeBackAttempt(String key) {
    jdbcClient
        .sql("UPDATE login_attempt SET attempts = attempts - 1 WHERE attempt_key = ?")
        .param(key)
        .update();
  }

  public void deleteAttempts(String key) {
    jdbcClient.sql("DELETE FROM login_attempt WHERE attempt_key = ?").param(key).update();
  }

  public void deleteExpiredAttempts(Instant now) {
    jdbcClient
        .sql("DELETE FROM login_attempt WHERE expires_at <= ?")
        .param(Timestamp.from(now))
        .update();
  }
}
