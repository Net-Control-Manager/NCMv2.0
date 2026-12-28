package com.ncm.app.dao;

import com.ncm.app.model.AdminAction;
import java.sql.Timestamp;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only (spec A2.2 AC26): never add a way to change or delete a row. */
@Repository
@RequiredArgsConstructor
public class AdminActionRepository {

  private final JdbcClient jdbcClient;

  public void add(AdminAction action) {
    jdbcClient
        .sql(
            """
            INSERT INTO admin_action (kind, admin_id, subject_id, happened_at)
            VALUES (:kind, :adminId, :subjectId, :happenedAt)
            """)
        .param("kind", action.kind().name())
        .param("adminId", action.adminId())
        .param("subjectId", action.subjectId())
        .param("happenedAt", Timestamp.from(action.happenedAt()))
        .update();
  }
}
