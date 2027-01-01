package com.ncm.app.dao;

import com.ncm.app.model.AdminAction;
import com.ncm.app.model.AdminActionFilter;
import com.ncm.app.model.RecordedAdminAction;
import java.sql.Timestamp;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only (spec A2.2 AC26): never add a way to change or delete a row. */
@Repository
@RequiredArgsConstructor
public class AdminActionRepository {

  private static final String MATCHING =
      " FROM admin_action WHERE admin_id = ANY(:adminIds) OR kind = ANY(:kinds)";

  private final JdbcClient jdbcClient;

  public void add(AdminAction action) {
    jdbcClient
        .sql(
            """
            INSERT INTO admin_action (kind, admin_id, subject_id, detail, happened_at)
            VALUES (:kind, :adminId, :subjectId, :detail, :happenedAt)
            """)
        .param("kind", action.kind().name())
        .param("adminId", action.adminId())
        .param("subjectId", action.subjectId())
        .param("detail", action.detail())
        .param("happenedAt", Timestamp.from(action.happenedAt()))
        .update();
  }

  public List<RecordedAdminAction> find(
      AdminActionFilter filter, Sort.Direction direction, long limit) {
    String order = " ORDER BY happened_at %1$s, admin_action.id %1$s LIMIT :limit";
    return jdbcClient
        .sql(
            "SELECT 'action-' || id AS id, kind, admin_id, subject_id, detail, happened_at"
                + MATCHING
                + order.formatted(direction))
        .param("adminIds", filter.adminIdArray())
        .param("kinds", filter.kindArray())
        .param("limit", limit)
        .query(RecordedAdminAction.class)
        .list();
  }

  public long count(AdminActionFilter filter) {
    return jdbcClient
        .sql("SELECT count(*)" + MATCHING)
        .param("adminIds", filter.adminIdArray())
        .param("kinds", filter.kindArray())
        .query(Long.class)
        .single();
  }
}
