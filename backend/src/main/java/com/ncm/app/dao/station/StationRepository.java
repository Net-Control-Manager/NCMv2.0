package com.ncm.app.dao.station;

import com.ncm.app.model.station.Station;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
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

  /**
   * Makes others who ask for the same callsign wait until this transaction ends. A lock on a row
   * isn't enough, because the Station may not exist yet. The first number is only for this lock.
   */
  @Query(
      value = "SELECT count(*) FROM pg_advisory_xact_lock(2004, hashtext(:callsign))",
      nativeQuery = true)
  long lockCallsign(@Param("callsign") String callsign);
}
