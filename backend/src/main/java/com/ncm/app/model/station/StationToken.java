package com.ncm.app.model.station;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/**
 * A browser that is signed in with a callsign (spec A2.2 §3.4), as stored: never with its token,
 * only with the token's hash. It belongs to exactly one Station, with or without an FCC license. It
 * has no expiry of its own (owner's decision), but a temporary Station has one.
 */
@Entity
@Table(name = "station_token")
@Getter
public class StationToken {

  @Id private UUID id;

  private String tokenHash;

  /** Null for a temporary Station. */
  private Long stationId;

  /** Null for a Station with an FCC license. */
  private UUID temporaryStationId;

  private Instant createdAt;

  private Instant lastUsedAt;

  protected StationToken() {}

  private StationToken(String tokenHash, Long stationId, UUID temporaryStationId) {
    this.id = UUID.randomUUID();
    this.tokenHash = tokenHash;
    this.stationId = stationId;
    this.temporaryStationId = temporaryStationId;
    this.createdAt = Instant.now();
    this.lastUsedAt = createdAt;
  }

  public static StationToken ofStation(String tokenHash, long stationId) {
    return new StationToken(tokenHash, stationId, null);
  }

  public static StationToken ofTemporaryStation(String tokenHash, UUID temporaryStationId) {
    return new StationToken(tokenHash, null, temporaryStationId);
  }
}
