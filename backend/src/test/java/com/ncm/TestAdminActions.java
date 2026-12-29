package com.ncm;

import com.ncm.app.config.security.AccountName;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Reads the record of Admin actions, which nothing in the app does yet. */
@Component
@RequiredArgsConstructor
public class TestAdminActions {

  private final JdbcTemplate jdbcTemplate;

  /** What was done to this Admin, User or station token, oldest first. */
  public List<String> on(UUID subjectId) {
    return on(subjectId.toString());
  }

  /** For what has no UUID. */
  public List<String> on(String subjectId) {
    return jdbcTemplate.queryForList(
        "SELECT concat_ws(' by ', kind, admin_id) FROM admin_action WHERE subject_id = ? ORDER BY id",
        String.class,
        subjectId);
  }

  /** How {@link #on} shows an action of this Admin. */
  public static String by(AccountName admin, String kind) {
    return kind + " by " + admin.id();
  }
}
