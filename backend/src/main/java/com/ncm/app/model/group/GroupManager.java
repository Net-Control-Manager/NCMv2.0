package com.ncm.app.model.group;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** A User who manages a Group. All managers of a Group have equal rights (spec A3.1 §5.3). */
@Entity
@Table(name = "group_manager")
@Getter
public class GroupManager {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private UUID groupId;
  private UUID userId;

  /** Null if an Admin added them. */
  private UUID addedByUserId;

  private Instant dateAdded;

  protected GroupManager() {}

  public GroupManager(UUID groupId, UUID userId, UUID addedByUserId) {
    this.groupId = groupId;
    this.userId = userId;
    this.addedByUserId = addedByUserId;
    this.dateAdded = Instant.now();
  }
}
