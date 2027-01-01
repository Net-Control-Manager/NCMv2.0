package com.ncm.app.model.systemstatus;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

/** Something that went wrong, once or repeatedly (spec A2.7 AC22). */
@Entity
@Table(name = "system_error")
@Getter
public class SystemError {

  @Id private Long id;

  private String kind;
  private String subject;
  private String detail;
  private int occurrences;
  private Instant firstAt;
  private Instant lastAt;
  private Instant solvedAt;

  protected SystemError() {}

  public boolean isSolved() {
    return solvedAt != null;
  }
}
