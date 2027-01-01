package com.ncm.app.model.group;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.Getter;

/** Something with a name that a Group saves for its nets, and that is never erased. */
@MappedSuperclass
@Getter
public abstract class GroupEntry {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private UUID groupId;
  private String name;
  private boolean isDeleted;

  @Version private long version;

  protected GroupEntry() {}

  protected GroupEntry(UUID groupId, String name) {
    this.groupId = groupId;
    this.name = name;
  }

  protected void rename(String name) {
    this.name = name;
  }

  public void markDeleted() {
    isDeleted = true;
  }
}
