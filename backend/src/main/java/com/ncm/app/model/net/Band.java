package com.ncm.app.model.net;

import com.ncm.app.model.DefaultOrCustomEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** A part of the radio spectrum, or a fixed choice such as "Rptr 1". */
@Entity
@Table(name = "band")
public class Band extends DefaultOrCustomEntry {

  protected Band() {}

  public Band(String name, UUID ownerId) {
    super(name, ownerId);
  }

  /** A default one. */
  public Band(String name, int position) {
    super(name, position);
  }
}
