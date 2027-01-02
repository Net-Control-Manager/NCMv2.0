package com.ncm.app.model.group;

import com.ncm.app.model.DefaultOrCustomEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** What kind of organization a Group is, for example a club. */
@Entity
@Table(name = "group_type")
public class GroupType extends DefaultOrCustomEntry {

  protected GroupType() {}

  public GroupType(String name, UUID ownerId) {
    super(name, ownerId);
  }

  /** A default one. */
  public GroupType(String name, int position) {
    super(name, position);
  }
}
