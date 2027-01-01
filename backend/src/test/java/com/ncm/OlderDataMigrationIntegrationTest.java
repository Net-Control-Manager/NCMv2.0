package com.ncm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Migrations that fill in something for the rows that an older NCM already had. */
class OlderDataMigrationIntegrationTest extends IntegrationTest {

  private static final UUID FIRST = UUID.randomUUID();
  private static final UUID SECOND = UUID.randomUUID();

  private final JdbcTemplate olderDatabase =
      new JdbcTemplate(olderDatabaseFlyway("1").getConfiguration().getDataSource());

  @BeforeAll
  static void createDatabase() {
    createOlderDatabase();
  }

  @AfterAll
  static void dropDatabase() {
    dropOlderDatabase();
  }

  @BeforeEach
  void deleteEverything() {
    olderDatabaseFlyway("1").clean();
  }

  @Test
  void A26_AC1_existingStationsGetTheLicenseesNumber() {
    olderDatabaseFlyway("25").migrate();
    addStation(1, "AMATEUR");
    addStation(2, "GMRS");
    addStation(3, "AMATEUR");
    addLicense("amateur_license", 1, "0001234567");
    addLicense("gmrs_license", 2, "0007654321");

    olderDatabaseFlyway("26").migrate();

    assertThat(olderDatabase.queryForList("SELECT frn FROM station ORDER BY id", String.class))
        .containsExactly("0001234567", "0007654321", null);
  }

  @Test
  void A27_AC28_theRecordedFirstAdminBecomesTheOwnerAlsoBesideOthers() {
    olderDatabaseFlyway("27").migrate();
    addAdmin(FIRST, true);
    addAdmin(SECOND, true);
    recordFirstAdmin(SECOND);

    assertThat(ownersAfterTheMigration()).containsExactly(SECOND);
  }

  @Test
  void A27_AC28_withoutARecordTheOnlyAdminWithCompletedSetupBecomesTheOwner() {
    olderDatabaseFlyway("27").migrate();
    addAdmin(FIRST, false);
    addAdmin(SECOND, true);

    assertThat(ownersAfterTheMigration()).containsExactly(SECOND);
  }

  @Test
  void A27_AC28_withoutARecordNobodyIsChosenAmongSeveralAdmins() {
    olderDatabaseFlyway("27").migrate();
    addAdmin(FIRST, true);
    addAdmin(SECOND, true);

    assertThat(ownersAfterTheMigration()).isEmpty();
  }

  @Test
  void A27_AC28_withoutARecordAnAdminWithoutCompletedSetupIsNotChosen() {
    olderDatabaseFlyway("27").migrate();
    addAdmin(FIRST, false);

    assertThat(ownersAfterTheMigration()).isEmpty();
  }

  @Test
  void A27_AC28_ifTheRecordedFirstAdminWasRemovedNobodyTakesTheirPlace() {
    olderDatabaseFlyway("27").migrate();
    addAdmin(FIRST, true);
    addAdmin(SECOND, true);
    recordFirstAdmin(FIRST);
    olderDatabase.update("UPDATE admin_account SET is_deleted = true WHERE id = ?", FIRST);

    assertThat(ownersAfterTheMigration()).isEmpty();
  }

  private List<UUID> ownersAfterTheMigration() {
    olderDatabaseFlyway("28").migrate();
    return olderDatabase.queryForList("SELECT id FROM admin_account WHERE is_owner", UUID.class);
  }

  private void addAdmin(UUID id, boolean isSetupCompleted) {
    olderDatabase.update(
        "INSERT INTO admin_account (id, email, password_hash) VALUES (?, ?, 'none')",
        id,
        id + "@example.com");
    olderDatabase.update(
        "INSERT INTO totp_secret (account_name, is_active, nonce, ciphertext)"
            + " VALUES (?, ?, '', '')",
        "admin:" + id,
        isSetupCompleted);
  }

  private void recordFirstAdmin(UUID id) {
    olderDatabase.update(
        "INSERT INTO admin_action (kind, subject_id, happened_at)"
            + " VALUES ('FIRST_ADMIN_CREATED', ?, now())",
        id);
  }

  private void addStation(long id, String licenseType) {
    olderDatabase.update(
        "INSERT INTO station (id, callsign, license_type, country, date_created, license_hash,"
            + " address_hash, version) VALUES (?, ?, ?, 'US', now(), '', '', 0)",
        id,
        "W1T" + id,
        licenseType);
  }

  private void addLicense(String table, long fccId, String frn) {
    olderDatabase.update(
        "INSERT INTO "
            + table
            + " (fcc_id, callsign, service_code, frn, is_damaged) VALUES (?, ?, 'XX', ?, false)",
        fccId,
        "W1T" + fccId,
        frn);
  }
}
