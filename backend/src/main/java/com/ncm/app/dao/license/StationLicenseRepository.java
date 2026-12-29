package com.ncm.app.dao.license;

import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseAddress;
import com.ncm.app.model.license.LicenseType;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The active FCC licenses as Stations need them, and how the two differ. */
@Repository
@RequiredArgsConstructor
public class StationLicenseRepository {

  private static final String SELECT_LICENSES =
      """
      SELECT '%s' AS type, license.fcc_id, license.callsign, license.entity_name,
        license.first_name, license.last_name, license.street, license.city, license.state,
        license.zip, license.is_damaged
      FROM %s license
      """;

  private final JdbcClient jdbcClient;

  /** Also finds a damaged one. */
  public Optional<License> findByCallsign(LicenseType type, String callsign) {
    return jdbcClient
        .sql(selectLicenses(type) + "WHERE license.callsign = ?")
        .param(callsign)
        .query(License.class)
        .optional();
  }

  /** Not of a damaged license. */
  public Optional<LicenseAddress> findAddress(LicenseType type, String callsign) {
    return jdbcClient
        .sql(
            "SELECT fcc_id, street, po_box FROM %s WHERE callsign = ? AND NOT is_damaged"
                .formatted(LicenseRepository.table(type)))
        .param(callsign)
        .query(LicenseAddress.class)
        .optional();
  }

  /**
   * Whether the FCC has an Active license with this callsign that couldn't be imported. If its
   * callsign can't be read either, the one of its active Station counts.
   */
  public boolean isUnreadable(String callsign) {
    return jdbcClient
        .sql(
            """
            SELECT EXISTS (
              SELECT 1 FROM unreadable_license license
                LEFT JOIN station ON station.id = license.fcc_id AND NOT station.is_deactivated
              WHERE coalesce(license.callsign, station.callsign) = ?)
            """)
        .param(callsign)
        .query(Boolean.class)
        .single();
  }

  /** The licenses of all active Stations, without damaged ones (AC19). */
  public List<License> findLicensesOfActiveStations(LicenseType type) {
    return findLicensesOfStations(type, "NOT station.is_deactivated");
  }

  /** The licenses whose Station was deactivated earlier, without damaged ones (AC18, AC19). */
  public List<License> findLicensesOfDeactivatedStations(LicenseType type) {
    return findLicensesOfStations(type, "station.is_deactivated");
  }

  /**
   * The active Stations whose license ended or now has another callsign (AC18). Not the ones with a
   * damaged license, or one that was left out of the import because it can't be read (AC19).
   */
  public List<Long> findIdsOfStationsWithoutTheirLicense(LicenseType type) {
    return jdbcClient
        .sql(
            """
            SELECT station.id
            FROM station LEFT JOIN %s license ON license.fcc_id = station.id
            WHERE station.license_type = ? AND NOT station.is_deactivated
              AND (license.fcc_id IS NULL
                OR (license.callsign <> station.callsign AND NOT license.is_damaged))
              AND NOT EXISTS (
                SELECT 1 FROM unreadable_license unreadable WHERE unreadable.fcc_id = station.id)
            """
                .formatted(LicenseRepository.table(type)))
        .param(type.name())
        .query(Long.class)
        .list();
  }

  private List<License> findLicensesOfStations(LicenseType type, String condition) {
    return jdbcClient
        .sql(
            selectLicenses(type)
                + "JOIN station ON station.id = license.fcc_id"
                + " WHERE NOT license.is_damaged AND "
                + condition
                + " ORDER BY license.callsign")
        .query(License.class)
        .list();
  }

  private static String selectLicenses(LicenseType type) {
    return SELECT_LICENSES.formatted(type, LicenseRepository.table(type));
  }
}
