package com.ncm.app.model.systemstatus;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

/** A stored log line (spec A2.7 AC20). */
@Entity
@Table(name = "system_log")
@Getter
public class SystemLogEntry {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Instant loggedAt;
  private String level;
  private String source;
  private String text;

  protected SystemLogEntry() {}

  public SystemLogEntry(SystemLogLine line) {
    loggedAt = line.loggedAt();
    level = line.level();
    source = line.source();
    text = line.text();
  }
}
