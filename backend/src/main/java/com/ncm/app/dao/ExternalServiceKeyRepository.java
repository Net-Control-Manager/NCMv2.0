package com.ncm.app.dao;

import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.model.StoredExternalServiceKey;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads and writes External Service Keys in the separate {@code ncm_config} database. */
@Repository
public class ExternalServiceKeyRepository {

  // One statement, so the key and its audit row are saved together or not at all.
  private static final String SAVE_KEY_AND_AUDIT_ROW =
      """
      WITH saved AS (
        INSERT INTO external_service_key (key_name, nonce, ciphertext, updated_at)
        VALUES (:keyName, :nonce, :ciphertext, :updatedAt)
        ON CONFLICT (key_name) DO UPDATE
          SET nonce = EXCLUDED.nonce,
              ciphertext = EXCLUDED.ciphertext,
              updated_at = EXCLUDED.updated_at
        RETURNING key_name, updated_at
      )
      INSERT INTO external_service_key_change (key_name, changed_at, admin_id)
      SELECT key_name, updated_at, :adminId FROM saved
      """;

  private static final String SELECT_KEYS =
      "SELECT key_name, nonce, ciphertext, updated_at FROM external_service_key";

  private final JdbcClient jdbcClient;

  public ExternalServiceKeyRepository(ConfigDatabase configDatabase) {
    this.jdbcClient = configDatabase.jdbcClient();
  }

  /** Records the Admin who made the change in the audit row. */
  public void saveKeyAndAuditRow(StoredExternalServiceKey key, UUID adminId) {
    jdbcClient
        .sql(SAVE_KEY_AND_AUDIT_ROW)
        .param("keyName", key.keyName())
        .param("nonce", key.nonce())
        .param("ciphertext", key.ciphertext())
        .param("updatedAt", Timestamp.from(key.updatedAt()))
        .param("adminId", adminId)
        .update();
  }

  public Optional<StoredExternalServiceKey> findKey(String keyName) {
    return jdbcClient
        .sql(SELECT_KEYS + " WHERE key_name = ?")
        .param(keyName)
        .query(StoredExternalServiceKey.class)
        .optional();
  }

  public List<StoredExternalServiceKey> findAllKeys() {
    return jdbcClient.sql(SELECT_KEYS).query(StoredExternalServiceKey.class).list();
  }
}
