package com.ncm.app.model.group;

import com.ncm.app.model.net.BandFrequency;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.Getter;

/** A frequency that a Group often uses (spec A3.1 §3.1). */
@Entity
@Table(name = "group_frequency")
@Getter
public class GroupFrequency {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private UUID groupId;
  @Embedded private BandFrequency frequency;

  /** The place in the Group's list, from 0. */
  private int position;

  @Version private long version;

  protected GroupFrequency() {}

  public GroupFrequency(UUID groupId, BandFrequency frequency, int position) {
    this.groupId = groupId;
    this.frequency = frequency;
    this.position = position;
  }

  public void changeFrequency(BandFrequency frequency) {
    this.frequency = frequency;
  }

  public void moveTo(int position) {
    this.position = position;
  }
}
