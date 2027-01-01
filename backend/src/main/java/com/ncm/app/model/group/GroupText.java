package com.ncm.app.model.group;

import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** A text that the NCO reads aloud: a Preamble or a Closing (spec A3.1 §3.1). */
@MappedSuperclass
@Getter
public abstract class GroupText extends GroupEntry {

  /** HTML. Only the allowed formatting may be stored (spec A3.5 AC4). */
  private String text;

  private UUID addedByUserId;
  private Instant dateAdded;

  protected GroupText() {}

  protected GroupText(UUID groupId, String name, String text, UUID addedByUserId) {
    super(groupId, name);
    this.text = text;
    this.addedByUserId = addedByUserId;
    this.dateAdded = Instant.now();
  }

  public void change(String name, String text) {
    rename(name);
    this.text = text;
  }
}
