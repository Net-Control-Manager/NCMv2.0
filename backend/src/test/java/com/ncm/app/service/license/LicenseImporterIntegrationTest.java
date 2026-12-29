package com.ncm.app.service.license;

import static com.ncm.FccStandIn.AMATEUR;
import static com.ncm.FccStandIn.GMRS;
import static com.ncm.TestLicenseFile.HOLDERS;
import static com.ncm.TestLicenseFile.LICENSES;
import static com.ncm.TestLicenseFile.holderRow;
import static com.ncm.TestLicenseFile.licenseRow;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ncm.FccStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestLicenseFile;
import com.ncm.TestLicenses;
import com.ncm.TestSystemErrors;
import com.ncm.app.service.email.AdminNoticeService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ExtendWith(OutputCaptureExtension.class)
class LicenseImporterIntegrationTest extends IntegrationTest {

  private static final String NEXT_WEEK = "Sun Jan  3 12:05:54 EST 2027";

  private final LicenseImporter licenseImporter;
  private final TestLicenses testLicenses;
  private final JdbcTemplate jdbcTemplate;
  private final TestSystemErrors testSystemErrors;

  @MockitoBean private AdminNoticeService adminNoticeService;

  @Autowired
  LicenseImporterIntegrationTest(
      LicenseImporter licenseImporter,
      TestLicenses testLicenses,
      JdbcTemplate jdbcTemplate,
      TestSystemErrors testSystemErrors) {
    this.licenseImporter = licenseImporter;
    this.testLicenses = testLicenses;
    this.jdbcTemplate = jdbcTemplate;
    this.testSystemErrors = testSystemErrors;
  }

  @BeforeEach
  @AfterEach
  void deleteLicenses() {
    FccStandIn.reset();
    testLicenses.deleteAll();
  }

  @Test
  void AC8_importsEveryFieldOfAnAmateurLicense() {
    importAmateur(TestLicenseFile.amateur().amateurLicense(123, "W1TST"));

    assertThat(jdbcTemplate.queryForMap("SELECT * FROM amateur_license"))
        .containsExactlyInAnyOrderEntriesOf(
            Map.ofEntries(
                Map.entry("fcc_id", 123L),
                Map.entry("callsign", "W1TST"),
                Map.entry("service_code", "HA"),
                Map.entry("grant_date", Date.valueOf("2020-03-09")),
                Map.entry("expiry_date", Date.valueOf("2030-03-10")),
                Map.entry("entity_name", "Example, Robin Q"),
                Map.entry("first_name", "Robin"),
                Map.entry("middle_initial", "Q"),
                Map.entry("last_name", "Example"),
                Map.entry("name_suffix", "Jr"),
                Map.entry("street", "1 Test \"Road\""),
                Map.entry("city", "Testville"),
                Map.entry("state", "MO"),
                Map.entry("zip", "640630001"),
                Map.entry("po_box", "12"),
                Map.entry("attention_line", "Front desk"),
                Map.entry("frn", "0001234567"),
                Map.entry("is_damaged", false),
                Map.entry("operator_class", "E"),
                Map.entry("trustee_callsign", "K1TST"),
                Map.entry("trustee_name", "Example, Alex"),
                Map.entry("previous_callsign", "KA1TST")));
  }

  @Test
  void AC8_importsOnlyActiveLicenses() {
    importGmrs(
        TestLicenseFile.gmrs()
            .gmrsLicense(1, "WRAB001")
            .row(LICENSES, licenseRow(2, "WRAB001", "E", "ZA"))
            .row(HOLDERS, holderRow(2, "WRAB001")));

    assertThat(jdbcTemplate.queryForMap("SELECT * FROM gmrs_license"))
        .containsEntry("fcc_id", 1L)
        .containsEntry("service_code", "ZA")
        .containsEntry("state", "MO")
        .containsEntry("frn", "0001234567");
  }

  @Test
  void AC4_theSameFileIsSkippedAndTheBackupStays(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(1));
    importGmrs(TestLicenseFile.gmrs(2).date(NEXT_WEEK));

    importGmrs(TestLicenseFile.gmrs(3).date(NEXT_WEEK));

    assertThat(gmrs()).isEqualTo(2);
    assertThat(gmrsBackup()).isEqualTo(1);
    verify(adminNoticeService, never())
        .sendToAdmins(any(), argThat(values -> "GMRS".equals(values.get("licenseType"))));
    assertThat(log)
        .contains("GMRS license import skipped: no newer file than 2027-01-03T17:05:54Z");
  }

  @Test
  void AC4_anOlderFileIsSkipped() {
    importGmrs(TestLicenseFile.gmrs(2).date(NEXT_WEEK));

    importGmrs(TestLicenseFile.gmrs(3));

    assertThat(gmrs()).isEqualTo(2);
  }

  @Test
  void AC5_aDamagedZipIsRefusedAndTheCurrentLicensesStay(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(2));
    byte[] zip = TestLicenseFile.gmrs(3).date(NEXT_WEEK).toZip();
    zip[zip.length / 2] ^= 1;
    FccStandIn.serve(GMRS, zip);

    licenseImporter.importLicenses();

    assertThat(gmrs()).isEqualTo(2);
    assertThat(log).contains("GMRS license import refused: The zip file is damaged.");
    // Spec A2.7 AC22.
    assertThat(testSystemErrors.about("GMRS"))
        .containsExactly("LICENSE_IMPORT_FAILED: The zip file is damaged.");
  }

  @Test
  void AC5_aDifferentLineCountIsRefused(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(3).lineCount(LICENSES, 4));

    assertThat(gmrs()).isZero();
    assertThat(log).contains("GMRS license import refused: HD.dat has 3 lines instead of 4.");
  }

  @Test
  void AC5_anActiveLicenseWithoutAHolderIsRefused(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(3).row(LICENSES, licenseRow(1, "WRZZ001", "A", "ZA")));

    assertThat(gmrs()).isZero();
    assertThat(log).contains("GMRS license import refused: 1 active licenses have no holder.");
  }

  @Test
  void AC5_aRefusedAnswerOfTheServerChangesNothing(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(2));
    FccStandIn.reset();

    licenseImporter.importLicenses();

    assertThat(gmrs()).isEqualTo(2);
    assertThat(log).contains("GMRS license import refused: The FCC's server answered HTTP 404.");
  }

  @Test
  void AC5_AC15_aDownloadThatIsTooLargeIsRefusedAndAdminsAreTold() throws IOException {
    importGmrs(TestLicenseFile.gmrs(2));
    FccStandIn.serveZeros(GMRS, 500 * 1024 * 1024 + 1);

    licenseImporter.importLicenses();

    assertThat(gmrs()).isEqualTo(2);
    assertThat(temporaryFiles()).isEmpty();
    verify(adminNoticeService)
        .sendToAdmins(
            "fcc-license-import-failed",
            Map.of("licenseType", "GMRS", "reason", "The file is larger than 500 MB."));
  }

  @Test
  void AC6_tenPercentFewerLicensesIsAccepted() {
    importGmrs(TestLicenseFile.gmrs(100));

    importGmrs(TestLicenseFile.gmrs(90).date(NEXT_WEEK));

    assertThat(gmrs()).isEqualTo(90);
    assertThat(gmrsBackup()).isEqualTo(100);
  }

  @Test
  void AC6_moreThanTenPercentFewerIsRefused(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(100));

    importGmrs(TestLicenseFile.gmrs(89).date(NEXT_WEEK));

    assertThat(gmrs()).isEqualTo(100);
    assertThat(log).contains("The file has 89 licenses, and NCM has 100 now.");
  }

  @Test
  void AC6_aFileWithoutLicensesIsRefusedAlsoTheFirstTime(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs());

    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM fcc_license_import", Long.class))
        .isZero();
    assertThat(log).contains("The file has 0 licenses, and NCM has 0 now.");
  }

  @Test
  void AC6_AC7_oneUnusableLicenseInAThousandIsLeftOutAndCounted(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(999).gmrsLicense(1, "WRONG"));

    assertThat(gmrs()).isEqualTo(999);
    assertThat(log)
        .contains(
            "GMRS license import done: file of 2026-12-27T17:05:54Z,"
                + " 999 imported, 1 skipped, 0 damaged,");
  }

  @Test
  void AC7_aLicenseWithADamagedHolderIsImportedWithoutTheHolder(CapturedOutput log) {
    importGmrs(
        TestLicenseFile.gmrs(999)
            .row(LICENSES, licenseRow(1, "WRZZ001", "A", "ZA"))
            .row(HOLDERS, holderRow(1, "WRZZ001") + "|"));

    assertThat(jdbcTemplate.queryForMap("SELECT * FROM gmrs_license WHERE is_damaged"))
        .containsEntry("callsign", "WRZZ001")
        .containsEntry("last_name", null)
        .containsEntry("street", null)
        .containsEntry("frn", null);
    assertThat(log).contains("1000 imported, 0 skipped, 1 damaged,");
  }

  /** The limit is checked after the tables were changed, so only the transaction brings it back. */
  @Test
  void AC6_AC9_tooManyUnusableLicensesAreRefusedAndNothingChanges(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(1));
    importGmrs(TestLicenseFile.gmrs(2).date(NEXT_WEEK));

    importGmrs(
        TestLicenseFile.gmrs(998).gmrsLicense(1, "WRONG").date("Sun Jan 10 12:05:54 EST 2027"));

    assertThat(gmrs()).isEqualTo(2);
    assertThat(gmrsBackup()).isEqualTo(1);
    assertThat(log).contains("1 of 999 active licenses can't be read completely.");
  }

  @Test
  void AC7_anAmateurLicenseWithoutAmateurDetailsCountsAsDamaged(CapturedOutput log) {
    importAmateur(
        TestLicenseFile.amateur()
            .row(LICENSES, licenseRow(1, "W1TST", "A", "HA"))
            .row(HOLDERS, holderRow(1, "W1TST")));

    assertThat(log).contains("1 of 1 active licenses can't be read completely.");
  }

  @Test
  void AC9_theBackupHoldsTheLicensesFromBefore() {
    importGmrs(TestLicenseFile.gmrs().gmrsLicense(1, "WRAB001"));

    importGmrs(TestLicenseFile.gmrs().gmrsLicense(2, "WRAB001").date(NEXT_WEEK));

    assertThat(jdbcTemplate.queryForList("SELECT fcc_id FROM gmrs_license_backup", Long.class))
        .containsExactly(1L);
    assertThat(jdbcTemplate.queryForList("SELECT fcc_id FROM gmrs_license", Long.class))
        .containsExactly(2L);
  }

  @Test
  void AC9_readersSeeOnlyCompleteVersions() {
    importGmrs(TestLicenseFile.gmrs(3000));
    FccStandIn.serve(GMRS, TestLicenseFile.gmrs(4000).date(NEXT_WEEK));
    Set<Long> seen = new ConcurrentSkipListSet<>();

    CompletableFuture<Void> nextImport =
        CompletableFuture.runAsync(licenseImporter::importLicenses);
    while (!nextImport.isDone()) {
      seen.add(gmrs());
    }
    nextImport.join();

    assertThat(seen).isSubsetOf(3000L, 4000L);
    assertThat(gmrs()).isEqualTo(4000);
  }

  @Test
  void AC10_theTemporaryFilesAndTheStagedRowsAreAlwaysDeleted() throws IOException {
    importGmrs(TestLicenseFile.gmrs(3));
    importGmrs(TestLicenseFile.gmrs(1).date(NEXT_WEEK));
    importAmateur(TestLicenseFile.amateur().lineCount(LICENSES, 7));

    assertThat(temporaryFiles()).isEmpty();
    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM license_staging", Long.class))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject("SELECT count(*) FROM license_holder_staging", Long.class))
        .isZero();
  }

  @Test
  void AC3_oneFailingFileDoesNotStopTheOther() {
    FccStandIn.serve(AMATEUR, new byte[100]);

    importGmrs(TestLicenseFile.gmrs(3));

    assertThat(gmrs()).isEqualTo(3);
  }

  /** Two active licenses with one callsign break a rule of the database. */
  @Test
  void AC14_anUnexpectedErrorIsLoggedWithoutTheRowThatCausedIt(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs().gmrsLicense(1, "WRAB001").gmrsLicense(2, "WRAB001"));

    assertThat(gmrs()).isZero();
    assertThat(log)
        .contains("GMRS license import failed: ")
        .contains("DuplicateKeyException")
        .doesNotContain("WRAB001");
    verify(adminNoticeService)
        .sendToAdmins(
            "fcc-license-import-failed",
            Map.of(
                "licenseType", "GMRS", "reason", "Unexpected error. NCM's log has the details."));
  }

  @Test
  void AC14_theLogNeverHoldsANameOrAddress(CapturedOutput log) {
    importGmrs(TestLicenseFile.gmrs(3));
    importGmrs(
        TestLicenseFile.gmrs()
            .row(LICENSES, licenseRow(1, "WRAB001", "A", "ZA"))
            .row(HOLDERS, holderRow(1, "WRAB001") + "|")
            .date(NEXT_WEEK));

    assertThat(log)
        .contains("GMRS license import done", "GMRS license import refused")
        .doesNotContain("Robin", "Example,", "Testville", "Test \"Road", "640630001");
  }

  private void importGmrs(TestLicenseFile file) {
    FccStandIn.serve(GMRS, file);
    licenseImporter.importLicenses();
  }

  private void importAmateur(TestLicenseFile file) {
    FccStandIn.serve(AMATEUR, file);
    licenseImporter.importLicenses();
  }

  private long gmrs() {
    return testLicenses.countGmrs();
  }

  private long gmrsBackup() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM gmrs_license_backup", Long.class);
  }

  private static List<Path> temporaryFiles() throws IOException {
    try (Stream<Path> files = Files.list(Path.of(System.getProperty("java.io.tmpdir")))) {
      return files
          .filter(file -> file.getFileName().toString().startsWith("fcc-licenses-"))
          .toList();
    }
  }
}
