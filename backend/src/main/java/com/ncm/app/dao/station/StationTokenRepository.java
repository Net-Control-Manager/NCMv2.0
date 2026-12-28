package com.ncm.app.dao.station;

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
 * Expects callsigns as {@code Callsigns.normalize} writes them. Every change is one statement, so a
 * token that ends at the same moment never causes an error.
 */
public interface StationTokenRepository extends JpaRepository<StationToken, UUID> {

  /** Returns 0 if the token has ended or never existed. */
  @Modifying
  @Query("UPDATE StationToken token SET token.lastUsedAt = :now WHERE token.tokenHash = :tokenHash")
  int markUsed(@Param("tokenHash") String tokenHash, @Param("now") Instant now);

  @Query("SELECT token.callsign FROM StationToken token WHERE token.tokenHash = :tokenHash")
  Optional<String> findCallsign(@Param("tokenHash") String tokenHash);

  Page<StationToken> findByCallsignContaining(String partOfCallsign, Pageable pageable);

  @Modifying
  @Query("DELETE FROM StationToken token WHERE token.tokenHash = :tokenHash")
  void deleteByHash(@Param("tokenHash") String tokenHash);

  /** Returns 0 if there is no such token. */
  @Modifying
  @Query("DELETE FROM StationToken token WHERE token.id = :id")
  int deleteToken(@Param("id") UUID id);

  @Modifying
  @Query("DELETE FROM StationToken token WHERE token.callsign = :callsign")
  void deleteByCallsign(@Param("callsign") String callsign);
}
