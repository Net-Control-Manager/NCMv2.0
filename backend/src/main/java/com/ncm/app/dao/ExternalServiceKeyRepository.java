package com.ncm.app.dao;

import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.model.AdminActionFilter;
import com.ncm.app.model.RecordedAdminAction;
import com.ncm.app.model.StoredExternalServiceKey;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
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

  private static final String MATCHING_CHANGES =
      """
       FROM external_service_key_change
      WHERE admin_id = ANY(:adminIds) OR 'EXTERNAL_SERVICE_KEY_CHANGED' = ANY(:kinds)
      """;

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

  /** The record of who changed which key (spec A2.7 AC24). */
  public List<RecordedAdminAction> findChanges(
      AdminActionFilter filter, Sort.Direction direction, long limit) {
    String columns =
        """
        SELECT 'key-' || id AS id, 'EXTERNAL_SERVICE_KEY_CHANGED' AS kind, admin_id,
          key_name AS subject_id, NULL AS detail, changed_at AS happened_at
        """;
    String order =
        "ORDER BY changed_at %1$s, external_service_key_change.id %1$s LIMIT :limit"
            .formatted(direction);
    return jdbcClient
        .sql(columns + MATCHING_CHANGES + order)
        .param("adminIds", filter.adminIdArray())
        .param("kinds", filter.kindArray())
        .param("limit", limit)
        .query(RecordedAdminAction.class)
        .list();
  }

  public long countChanges(AdminActionFilter filter) {
    return jdbcClient
        .sql("SELECT count(*)" + MATCHING_CHANGES)
        .param("adminIds", filter.adminIdArray())
        .param("kinds", filter.kindArray())
        .query(Long.class)
        .single();
  }
}
