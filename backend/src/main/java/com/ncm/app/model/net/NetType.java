package com.ncm.app.model.net;

import com.ncm.app.model.DefaultOrCustomEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** What a net is for, for example training. */
@Entity
@Table(name = "net_type")
public class NetType extends DefaultOrCustomEntry {

  protected NetType() {}

  public NetType(String name, UUID ownerId) {
    super(name, ownerId);
  }

  /** A default one. */
  public NetType(String name, int position) {
    super(name, position);
  }
}
