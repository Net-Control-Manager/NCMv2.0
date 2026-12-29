package com.ncm;

import static org.awaitility.Awaitility.await;

import com.ncm.app.dao.license.LicenseImportLock;
import com.ncm.app.dao.license.LicenseImportLockRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Clears and counts the imported licenses. */
@Component
@RequiredArgsConstructor
public class TestLicenses {

  private static final List<String> TABLES =
      List.of(
          "gmrs_license",
          "amateur_license",
          "gmrs_license_backup",
          "amateur_license_backup",
          "fcc_license_import");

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
