package com.ncm.app.model.net;

import com.ncm.app.model.group.GroupEntry;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.BatchSize;

/** Callsigns that a Group puts into a net as pre-listed stations (spec A3.1 §3.1). */
@Entity
@Table(name = "roll_call")
@Getter
public class RollCall extends GroupEntry {

  /** In the order in which they are called. Each only once, in capitals. */
  @ElementCollection
  @CollectionTable(name = "roll_call_callsign", joinColumns = @JoinColumn(name = "roll_call_id"))
  @OrderColumn(name = "position")
  @Column(name = "callsign")
  @BatchSize(size = 50)
  private List<String> callsigns = new ArrayList<>();

  protected RollCall() {}

  public RollCall(UUID groupId, String name, List<String> callsigns) {
    super(groupId, name);
    this.callsigns.addAll(callsigns);
  }

  public void change(String name, List<String> callsigns) {
    rename(name);
    this.callsigns.clear();
    this.callsigns.addAll(callsigns);
  }
}
