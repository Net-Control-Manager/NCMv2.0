package com.ncm.app.model.group;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** What the NCO reads at the end of a net. */
@Entity
@Table(name = "group_closing")
public class GroupClosing extends GroupText {

  protected GroupClosing() {}

  public GroupClosing(UUID groupId, String name, String text, UUID addedByUserId) {
    super(groupId, name, text, addedByUserId);
  }
}
