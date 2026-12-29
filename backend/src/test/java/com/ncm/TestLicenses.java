package com.ncm;

import static org.awaitility.Awaitility.await;

import com.ncm.app.dao.license.LicenseImportLock;
import com.ncm.app.dao.license.LicenseImportLockRepository;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Adds, clears and counts the imported licenses. */
@Component
@RequiredArgsConstructor
public class TestLicenses {

  private static final List<String> TABLES =
      List.of(
          "gmrs_license",
          "amateur_license",
          "gmrs_license_backup",
          "amateur_license_backup",
          "fcc_license_import",
          "unreadable_license");

  private final JdbcTemplate jdbcTemplate;
  private final LicenseImportLockRepository licenseImportLockRepository;

  /** Taking the lock proves that nobody else has it. */
  public void awaitImportEnd() {
    await()
        .until(() -> {
          Optional<LicenseImportLock> lock = licenseImportLockRepository.tryLock();
          lock.ifPresent(LicenseImportLock::close);
          return lock.isPresent();
        });
  }

  public void deleteAll() {
    TABLES.forEach(table -> jdbcTemplate.update("DELETE FROM " + table));
  }

  /** An amateur license of a person with a street address. */
  public static License amateur(long fccId, String callsign) {
    return license(LicenseType.AMATEUR, fccId, callsign, "220 SE Green St");
  }

  public static License gmrs(long fccId, String callsign) {
    return license(LicenseType.GMRS, fccId, callsign, "220 SE Green St");
  }

  /**
   * @param street null for a license with only a PO box
   */
  public static License license(LicenseType type, long fccId, String callsign, String street) {
    return new License(
        type,
        fccId,
        callsign,
        "Example, Robin Q",
        "Robin",
        "Example",
        street,
        "Lee's Summit",
        "MO",
        "640630001",
        "0001234567",
        false);
  }

  /** Replaces the one with the same ID, as an import does. */
  public void save(License license) {
    String table = license.type() == LicenseType.AMATEUR ? "amateur_license" : "gmrs_license";
    delete(license);
    jdbcTemplate.update(
        "INSERT INTO "
            + table
            + " (fcc_id, callsign, service_code, entity_name, first_name, last_name, street, city,"
            + " state, zip, frn, is_damaged) VALUES (?, ?, 'HA', ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        license.fccId(),
        license.callsign(),
        license.entityName(),
        license.firstName(),
        license.lastName(),
        license.street(),
        license.city(),
        license.state(),
        license.zip(),
        license.frn(),
        license.isDamaged());
  }

  /** An amateur license that the FCC gave to someone who had another callsign before. */
  public void save(License license, String previousCallsign) {
    save(license);
    jdbcTemplate.update(
        "UPDATE amateur_license SET previous_callsign = ? WHERE fcc_id = ?",
        previousCallsign,
        license.fccId());
  }

  public void delete(License license) {
    String table = license.type() == LicenseType.AMATEUR ? "amateur_license" : "gmrs_license";
    jdbcTemplate.update("DELETE FROM " + table + " WHERE fcc_id = ?", license.fccId());
  }

  public void deleteAmateur() {
    jdbcTemplate.update("DELETE FROM amateur_license");
  }

  public List<String> gmrsCallsigns() {
    return jdbcTemplate.queryForList("SELECT callsign FROM gmrs_license", String.class);
  }

  public long countGmrs() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM gmrs_license", Long.class);
  }
}
