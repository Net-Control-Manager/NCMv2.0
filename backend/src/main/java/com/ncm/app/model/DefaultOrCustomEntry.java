package com.ncm.app.model;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.Getter;

/**
 * An entry of a list that Users choose from: a default one, or a custom one that only its owner
 * gets to choose (spec A3.1 §3.1).
 */
@MappedSuperclass
@Getter
public abstract class DefaultOrCustomEntry {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private String name;
  private boolean isDefault;

  /** The User who typed it. Null for a default entry. */
  private UUID ownerId;

  /** The place of a default entry in the list. Null for a custom one. */
  private Integer position;

  private boolean isDeleted;

  @Version private long version;

  protected DefaultOrCustomEntry() {}

  /** A custom entry. */
  protected DefaultOrCustomEntry(String name, UUID ownerId) {
    this.name = name;
    this.ownerId = ownerId;
  }

  /** A default entry. */
  protected DefaultOrCustomEntry(String name, int position) {
    this.name = name;
    this.isDefault = true;
    this.position = position;
  }

  public void rename(String name) {
    this.name = name;
  }

  public void markDeleted() {
    isDeleted = true;
  }
}
