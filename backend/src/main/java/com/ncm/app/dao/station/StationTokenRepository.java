package com.ncm.app.dao.station;

import com.ncm.app.model.station.StationSignIn;
import com.ncm.app.model.station.StationToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Every change is one statement, so a token that ends at the same moment never causes an error.
 *
 * <p>The token of a temporary Station works only if the Station was created after {@code
 * createdAfter}, whether or not the cleanup has run (spec A2.5 AC20).
 */
public interface StationTokenRepository extends JpaRepository<StationToken, UUID> {

  String SELECT_WORKING =
      """
      SELECT new com.ncm.app.model.station.StationSignIn(
        token.id, token.stationId, token.temporaryStationId,
        coalesce(station.callsign, temporary.callsign) AS callsign,
        token.createdAt, token.lastUsedAt)
      FROM StationToken token
      LEFT JOIN Station station ON station.id = token.stationId
      LEFT JOIN TemporaryStation temporary ON temporary.id = token.temporaryStationId
      WHERE (station.isDeactivated = false
        OR temporary.isDeleted = false AND temporary.createdAt > :createdAfter)
      """;

  Optional<StationToken> findByTokenHash(String tokenHash);

  /** Empty if the token has ended or never existed. */
  @Query(SELECT_WORKING + " AND token.tokenHash = :tokenHash")
  Optional<StationSignIn> findSignIn(
      @Param("tokenHash") String tokenHash, @Param("createdAfter") Instant createdAfter);

  /** Expects the part as {@code Callsigns.normalize} writes it. */
  @Query(
      SELECT_WORKING
          + " AND locate(:partOfCallsign, coalesce(station.callsign, temporary.callsign)) > 0")
  Page<StationSignIn> findByCallsignContaining(
      @Param("partOfCallsign") String partOfCallsign,
      @Param("createdAfter") Instant createdAfter,
      Pageable pageable);

  @Modifying
  @Query("UPDATE StationToken token SET token.lastUsedAt = :now WHERE token.tokenHash = :tokenHash")
  void markUsed(@Param("tokenHash") String tokenHash, @Param("now") Instant now);

  /** Returns 0 if there is no such token. */
  @Modifying
  @Query("DELETE FROM StationToken token WHERE token.id = :id")
  int deleteToken(@Param("id") UUID id);

  @Modifying
  @Query("DELETE FROM StationToken token WHERE token.stationId = :stationId")
  void deleteByStation(@Param("stationId") long stationId);

  @Modifying
  @Query(
      """
      DELETE FROM StationToken token WHERE token.temporaryStationId IN (
        SELECT station.id FROM TemporaryStation station WHERE station.createdAt <= :createdUntil)
      """)
  void deleteOfExpiredStations(@Param("createdUntil") Instant createdUntil);
}
