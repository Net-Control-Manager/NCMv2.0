package com.ncm.app.dao.login;

import com.ncm.app.config.SecretEncryption.EncryptedValue;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The encrypted TOTP secrets of accounts: an active one, and one that waits to be confirmed. */
@Repository
@RequiredArgsConstructor
public class TotpSecretRepository {

  private static final String SAVE_PENDING =
      """
      INSERT INTO totp_secret (account_name, is_active, nonce, ciphertext)
      VALUES (:accountName, false, :nonce, :ciphertext)
      ON CONFLICT (account_name, is_active) DO UPDATE
        SET nonce = EXCLUDED.nonce, ciphertext = EXCLUDED.ciphertext
      """;

  // Locks the row, so the secret can't be replaced between checking a code and saving the result.
  private static final String FIND_FOR_UPDATE =
      """
      SELECT nonce, ciphertext FROM totp_secret
      WHERE account_name = :accountName AND is_active = :isActive
      FOR UPDATE
      """;

  private static final String ACTIVATE_PENDING =
      """
      UPDATE totp_secret SET is_active = true, last_used_step = :usedStep
      WHERE account_name = :accountName AND NOT is_active
      """;

  private static final String USE_STEP =
      """
      UPDATE totp_secret SET last_used_step = :step
      WHERE account_name = :accountName AND is_active AND last_used_step < :step
      """;

  private final JdbcClient jdbcClient;

  /** Replaces an earlier secret that was never confirmed. */
  public void savePending(String accountName, EncryptedValue secret) {
    jdbcClient
        .sql(SAVE_PENDING)
        .param("accountName", accountName)
        .param("nonce", secret.nonce())
        .param("ciphertext", secret.ciphertext())
        .update();
  }

  public Optional<EncryptedValue> findPendingForUpdate(String accountName) {
    return findForUpdate(accountName, false);
  }

  public Optional<EncryptedValue> findActiveForUpdate(String accountName) {
    return findForUpdate(accountName, true);
  }

  public boolean existsActive(String accountName) {
    return jdbcClient
        .sql("SELECT EXISTS (SELECT 1 FROM totp_secret WHERE account_name = ? AND is_active)")
        .param(accountName)
        .query(Boolean.class)
        .single();
  }

  /** The pending secret replaces the active one. */
  public void activatePending(String accountName, long usedStep) {
    jdbcClient
        .sql("DELETE FROM totp_secret WHERE account_name = ? AND is_active")
        .param(accountName)
        .update();
    jdbcClient
        .sql(ACTIVATE_PENDING)
        .param("usedStep", usedStep)
        .param("accountName", accountName)
        .update();
  }

  /** Both the active secret and one that waits to be confirmed. */
  public void deleteSecrets(String accountName) {
    jdbcClient.sql("DELETE FROM totp_secret WHERE account_name = ?").param(accountName).update();
  }

  /** Returns false if a code of this step or a later one was already used. */
  public boolean useStep(String accountName, long step) {
    return jdbcClient.sql(USE_STEP).param("step", step).param("accountName", accountName).update()
        == 1;
  }

  private Optional<EncryptedValue> findForUpdate(String accountName, boolean isActive) {
    return jdbcClient
        .sql(FIND_FOR_UPDATE)
        .param("accountName", accountName)
        .param("isActive", isActive)
        .query(EncryptedValue.class)
        .optional();
  }
}
