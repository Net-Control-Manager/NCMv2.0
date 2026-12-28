package com.ncm.app.model.station;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/**
 * A browser that is signed in with a callsign (spec A2.2 §3.4), as stored: never with its token,
 * only with the token's hash. It has no expiry (owner's decision).
 */
@Entity
@Table(name = "station_token")
@Getter
public class StationToken {

  @Id private UUID id;

  private String tokenHash;
  private String callsign;
  private Instant createdAt;
  private Instant lastUsedAt;

  protected StationToken() {}

  /** Expects the callsign as {@code Callsigns.normalize} writes it. */
  public StationToken(String tokenHash, String callsign, Instant createdAt) {
    this.id = UUID.randomUUID();
    this.tokenHash = tokenHash;
    this.callsign = callsign;
    this.createdAt = createdAt;
    this.lastUsedAt = createdAt;
  }
}
