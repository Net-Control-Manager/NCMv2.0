package com.ncm.app.dao.station;

import com.ncm.app.model.station.Station;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Expects callsigns as {@code Callsigns.normalize} writes them. */
public interface StationRepository extends JpaRepository<Station, Long> {

  @Query(
      """
      SELECT station FROM Station station
      WHERE station.callsign = :callsign AND NOT station.isDeactivated
      """)
  Optional<Station> findActiveByCallsign(@Param("callsign") String callsign);

  /** Like {@link #findActiveByCallsign}, and locks it like {@link #lockActiveStation}. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT station FROM Station station
      WHERE station.callsign = :callsign AND NOT station.isDeactivated
      """)
  Optional<Station> lockActiveByCallsign(@Param("callsign") String callsign);

  /** Whoever else locks this Station waits until this transaction ends. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT station FROM Station station WHERE station.id = :id AND NOT station.isDeactivated")
  Optional<Station> lockActiveStation(@Param("id") long id);

  /** Like {@link #lockActiveStation}, but also finds a deactivated one. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT station FROM Station station WHERE station.id = :id")
  Optional<Station> lockStation(@Param("id") long id);

  /** Like {@link #lockStation}. The oldest first, like every lock on more than one Station. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT station FROM Station station WHERE station.id IN :ids ORDER BY station.id")
  List<Station> lockStations(@Param("ids") List<Long> ids);

  /**
   * The Stations with this callsign that a ham Station could replace: older ones that nothing has
   * replaced yet (spec A2.6 AC2). The latest first.
   */
  @Query(
      """
      SELECT station.id FROM Station station
      WHERE station.callsign = :callsign AND station.id < :id AND station.replacedByStationId IS NULL
        AND station.licenseType = 'AMATEUR'
        AND EXISTS (
          SELECT 1 FROM Station newer WHERE newer.id = :id AND newer.licenseType = 'AMATEUR')
      ORDER BY station.id DESC
      """)
  List<Long> findOlderHamStations(@Param("id") long id, @Param("callsign") String callsign);

  /** Like {@link #findOlderHamStations}, but only with the same registration number (FRN). */
  @Query(
      """
      SELECT station.id FROM Station station JOIN Station newer ON newer.id = :id
      WHERE station.callsign = :callsign AND station.id < :id AND station.frn = newer.frn
        AND station.replacedByStationId IS NULL
        AND station.licenseType = 'AMATEUR' AND newer.licenseType = 'AMATEUR'
      ORDER BY station.id DESC
      """)
  List<Long> findOlderOfSameLicensee(@Param("id") long id, @Param("callsign") String callsign);

  long countByDateCreatedAfter(Instant instant);

  /** The one that the User acts as first: the ham Station until they switch (spec A2.5 AC10). */
  @Query(
      """
      SELECT station FROM UserAccount user
      JOIN Station station ON station.id = user.hamStationId OR station.id = user.gmrsStationId
      WHERE user.id = :userId AND NOT station.isDeactivated
      ORDER BY CASE
        WHEN user.isGmrsStationChosen AND station.id = user.gmrsStationId THEN 0
        WHEN station.id = user.hamStationId THEN 1
        ELSE 2 END
      """)
  List<Station> findActiveStationsOfUser(@Param("userId") UUID userId);

  /** The new Stations without a location that Admins haven't been told about (AC23). */
  @Query(
      """
      SELECT station FROM Station station
      WHERE station.isLocationNoticeDue AND station.latLong IS NULL AND NOT station.isDeactivated
      ORDER BY station.callsign
      """)
  List<Station> findWithDueLocationNotice();

  @Modifying
  @Query("UPDATE Station station SET station.isLocationNoticeDue = false WHERE station.id IN :ids")
  void clearLocationNotices(@Param("ids") List<Long> ids);

  /**
   * Makes others who ask for the same callsign wait until this transaction ends. A lock on a row
   * isn't enough, because the Station may not exist yet. The first number is only for this lock.
   */
  @Query(
      value = "SELECT count(*) FROM pg_advisory_xact_lock(2004, hashtext(:callsign))",
      nativeQuery = true)
  long lockCallsign(@Param("callsign") String callsign);
}
