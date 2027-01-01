package com.ncm.app.model.group;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/**
 * An organization that hosts nets (spec A3.1 §3.1). Has another name in queries, because GROUP is a
 * reserved word there.
 */
@Entity(name = "NcmGroup")
@Table(name = "ncm_group")
@Getter
public class Group {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private String name;
  private UUID groupTypeId;

  /** In any form, also one that the FCC would never give out. */
  private String callsign;

  /** Optional. */
  private String website;

  /** Optional. */
  private String description;

  private Instant dateAdded;
  private boolean isDeleted;

  @Version private long version;

  protected Group() {}

  public Group(String name, UUID groupTypeId, String callsign) {
    this.name = name;
    this.groupTypeId = groupTypeId;
    this.callsign = callsign;
    this.dateAdded = Instant.now();
  }

  public void changeInformation(String name, UUID groupTypeId, String callsign) {
    this.name = name;
    this.groupTypeId = groupTypeId;
    this.callsign = callsign;
  }

  /** Null removes the website or the description. */
  public void describe(String website, String description) {
    this.website = website;
    this.description = description;
  }

  public void markDeleted() {
    this.isDeleted = true;
  }

  public void restore() {
    this.isDeleted = false;
  }
}
