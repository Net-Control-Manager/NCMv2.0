package com.ncm.app.model.station;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Someone without an FCC license who takes part in nets for a few days (spec A2.5 §3.4). */
@Entity
@Table(name = "temporary_station")
@Getter
public class TemporaryStation {

  /** It ends exactly this long after it was created (AC20). */
  public static final Duration LIFETIME = Duration.ofDays(7);

  @Id private UUID id;

  private String callsign;

  private Instant createdAt;

  private boolean isDeleted;

  protected TemporaryStation() {}
}
