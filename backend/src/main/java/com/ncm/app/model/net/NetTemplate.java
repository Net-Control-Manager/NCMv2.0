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
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Getter;
import org.hibernate.annotations.BatchSize;

/** The settings that a Group's nets start with (spec A3.1 §3.1). */
@Entity
@Table(name = "net_template")
@Getter
public class NetTemplate extends GroupEntry {

  /** May hold variables such as {@code {date}} (spec A3.4 AC3). */
  private String defaultNetName;

  private UUID netTypeId;

  /** Optional. Always of the same Group. */
  private UUID rollCallId;

  /** Each only once. */
  @ElementCollection
  @CollectionTable(name = "net_template_band", joinColumns = @JoinColumn(name = "net_template_id"))
  @OrderColumn(name = "position")
  @Column(name = "band_id")
  @BatchSize(size = 50)
  private List<UUID> bandIds = new ArrayList<>();

  /** The first one is the primary frequency. */
  @ElementCollection
  @CollectionTable(
      name = "net_template_frequency",
      joinColumns = @JoinColumn(name = "net_template_id"))
  @OrderColumn(name = "position")
  @BatchSize(size = 50)
  private List<BandFrequency> frequencies = new ArrayList<>();

  protected NetTemplate() {}

  public NetTemplate(UUID groupId, String name, String defaultNetName, UUID netTypeId) {
    super(groupId, name);
    this.defaultNetName = defaultNetName;
    this.netTypeId = netTypeId;
  }

  public void changeNames(String name, String defaultNetName) {
    rename(name);
    this.defaultNetName = defaultNetName;
  }

  public void changeSettings(NetTemplateSettings settings) {
    netTypeId = settings.netTypeId();
    rollCallId = settings.rollCallId();
    bandIds.clear();
    bandIds.addAll(settings.bandIds());
    frequencies.clear();
    frequencies.addAll(settings.frequencies());
  }

  /** Those of its frequencies too. */
  public Set<UUID> usedBandIds() {
    return Stream.concat(bandIds.stream(), frequencies.stream().map(BandFrequency::bandId))
        .collect(Collectors.toSet());
  }

  public void removeRollCall() {
    rollCallId = null;
  }
}
