package com.ncm.app.dao.license;

import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The active FCC licenses as Stations need them. */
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

  private static String selectLicenses(LicenseType type) {
    return SELECT_LICENSES.formatted(type, LicenseRepository.table(type));
  }
}
