package com.ncm.app.dao.station;

import com.ncm.app.model.station.TemporaryStation;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Expects callsigns as {@code Callsigns.normalize} writes them. */
public interface TemporaryStationRepository extends JpaRepository<TemporaryStation, UUID> {

  /**
   * Returns 0, and saves nothing, if an active one has this callsign. If two ask at the same
   * moment, the second waits for the first.
   */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO temporary_station (id, callsign, created_at) VALUES (:id, :callsign, :now)
          ON CONFLICT DO NOTHING
          """,
      nativeQuery = true)
  int insertIfCallsignIsFree(
      @Param("id") UUID id, @Param("callsign") String callsign, @Param("now") Instant now);

  @Modifying
  @Query("UPDATE TemporaryStation station SET station.isDeleted = true WHERE station.id = :id")
  void markDeleted(@Param("id") UUID id);

  @Modifying
  @Query(
      """
      UPDATE TemporaryStation station SET station.isDeleted = true
      WHERE NOT station.isDeleted AND station.createdAt <= :createdUntil
      """)
  void markExpiredDeleted(@Param("createdUntil") Instant createdUntil);
}
