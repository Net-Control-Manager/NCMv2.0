package com.ncm;

import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Reads the recorded errors, without waiting for the job that stores them. */
@Component
@RequiredArgsConstructor
public class TestSystemErrors {

  private final SystemErrorRecorder systemErrorRecorder;
  private final JdbcTemplate jdbcTemplate;

  /** As "kind: detail". */
  public List<String> about(String subject) {
    systemErrorRecorder.storeWaitingErrors();
    return jdbcTemplate.queryForList(
        "SELECT kind || ': ' || detail FROM system_error WHERE subject = ? ORDER BY kind",
        String.class,
        subject);
  }

  /** The details of all. */
  public List<String> all() {
    systemErrorRecorder.storeWaitingErrors();
    return jdbcTemplate.queryForList("SELECT detail FROM system_error", String.class);
  }

  public void deleteAll() {
    systemErrorRecorder.storeWaitingErrors();
    jdbcTemplate.update("DELETE FROM system_error");
  }
}
