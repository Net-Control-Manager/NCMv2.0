package com.ncm.app.dao.login;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class EmailCodeRepository {

  private static final String SAVE_LATEST =
      """
      INSERT INTO email_code (account_name, code_hash, expires_at)
      VALUES (:accountName, :codeHash, :expiresAt)
      ON CONFLICT (account_name) DO UPDATE
        SET code_hash = EXCLUDED.code_hash, attempts = 0, expires_at = EXCLUDED.expires_at
      """;

  // One statement, so guesses sent at the same time can't all pass before the first is counted.
  private static final String COUNT_ATTEMPT =
      """
      UPDATE email_code SET attempts = attempts + 1
      WHERE account_name = :accountName AND attempts < :maxAttempts AND expires_at > :now
      RETURNING code_hash
      """;

  private final JdbcClient jdbcClient;

  /** Replaces the account's earlier code. */
  public void saveLatest(String accountName, String codeHash, Instant expiresAt) {
    jdbcClient
        .sql(SAVE_LATEST)
        .param("accountName", accountName)
        .param("codeHash", codeHash)
        .param("expiresAt", Timestamp.from(expiresAt))
        .update();
  }

  /**
   * Returns the hash of the account's code, or empty if no code works now. Locks the code until the
   * end of the transaction, so nobody else can use it meanwhile.
   */
  public Optional<String> countAttempt(String accountName, int maxAttempts, Instant now) {
    return jdbcClient
        .sql(COUNT_ATTEMPT)
        .param("accountName", accountName)
        .param("maxAttempts", maxAttempts)
        .param("now", Timestamp.from(now))
        .query(String.class)
        .optional();
  }

  public void deleteCode(String accountName) {
    jdbcClient.sql("DELETE FROM email_code WHERE account_name = ?").param(accountName).update();
  }
}
