package com.ncm.app.model.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** What the NCO reads at the start of a net. */
@Entity
@Table(name = "group_preamble")
public class GroupPreamble extends GroupText {

  protected GroupPreamble() {}

  public GroupPreamble(UUID groupId, String name, String text, UUID addedByUserId) {
    super(groupId, name, text, addedByUserId);
  }
}
