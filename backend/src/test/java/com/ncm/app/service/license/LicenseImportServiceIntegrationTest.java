package com.ncm.app.service.license;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.ncm.FccStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestLicenseFile;
import com.ncm.TestLicenses;
import com.ncm.app.config.FccLicenseSettings;
import com.ncm.app.dao.license.LicenseImportLockRepository;
import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.service.email.AdminNoticeService;
import com.ncm.app.service.station.StationSyncService;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

class LicenseImportServiceIntegrationTest extends IntegrationTest {

  private final LicenseImportService licenseImportService;
  private final LicenseImportLockRepository licenseImportLockRepository;
  private final LicenseImporter licenseImporter;
  private final LicenseRepository licenseRepository;
  private final StationSyncService stationSyncService;
  private final AsyncTaskExecutor applicationTaskExecutor;
  private final TestLicenses testLicenses;
  private final MockMvc mockMvc;

  @MockitoBean private AdminNoticeService adminNoticeService;

  @Autowired
  LicenseImportServiceIntegrationTest(
      LicenseImportService licenseImportService,
      LicenseImportLockRepository licenseImportLockRepository,
      LicenseImporter licenseImporter,
      LicenseRepository licenseRepository,
      StationSyncService stationSyncService,
      AsyncTaskExecutor applicationTaskExecutor,
      TestLicenses testLicenses,
      MockMvc mockMvc) {
    this.licenseImportService = licenseImportService;
    this.licenseImportLockRepository = licenseImportLockRepository;
    this.licenseImporter = licenseImporter;
    this.licenseRepository = licenseRepository;
    this.stationSyncService = stationSyncService;
    this.applicationTaskExecutor = applicationTaskExecutor;
    this.testLicenses = testLicenses;
    this.mockMvc = mockMvc;
  }

  @BeforeEach
  @AfterEach
  void deleteLicenses() {
    FccStandIn.reset();
    testLicenses.awaitImportEnd();
    testLicenses.deleteAll();
  }

  @Test
  void AC13_aSecondImportDoesNotStartWhileOneIsRunning() {
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs(3));
    CountDownLatch answer = FccStandIn.hold();

    assertThat(licenseImportService.startImport()).isTrue();
    assertThat(licenseImportService.startImport()).isFalse();
    assertThat(testLicenses.countGmrs()).isZero();

    answer.countDown();
    await().untilAsserted(() -> assertThat(testLicenses.countGmrs()).isEqualTo(3));
  }

  @Test
  void AC13_anImportCanStartAgainAfterOneThatFailed() {
    assertThat(licenseImportService.startImport()).isTrue();

    await().until(licenseImportService::startImport);
  }

  @Test
  void AC11_theFirstImportRunsWhileTheBackendIsHealthy() throws Exception {
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs(3));
    CountDownLatch answer = FccStandIn.hold();

    serviceWithFirstImport(true).startFirstImport();

    mockMvc.perform(get("/actuator/health")).andExpect(jsonPath("$.status").value("UP"));
    assertThat(licenseImportService.startImport()).as("no import is running").isFalse();
    answer.countDown();
    await().untilAsserted(() -> assertThat(testLicenses.countGmrs()).isEqualTo(3));
  }

  @Test
  void AC11_oneEmptyTableIsEnoughAndNoneIsNot() {
    importBothTypes("WRAB001");
    serveBothTypes("WRAB002", "Sun Jan  3 12:05:54 EST 2027");

    serviceWithFirstImport(true).startFirstImport();
    testLicenses.awaitImportEnd();
    assertThat(testLicenses.gmrsCallsigns()).containsExactly("WRAB001");

    testLicenses.deleteAmateur();
    serviceWithFirstImport(true).startFirstImport();
    testLicenses.awaitImportEnd();
    assertThat(testLicenses.gmrsCallsigns()).containsExactly("WRAB002");
  }

  @Test
  void AC11_aSettingTurnsTheFirstImportOffAsInTheseTests() {
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs(3));

    serviceWithFirstImport(false).startFirstImport();
    licenseImportService.startFirstImport();

    testLicenses.awaitImportEnd();
    assertThat(testLicenses.countGmrs()).isZero();
  }

  private void importBothTypes(String gmrsCallsign) {
    serveBothTypes(gmrsCallsign, "Sun Dec 27 12:05:54 EST 2026");
    licenseImporter.importLicenses();
  }

  private static void serveBothTypes(String gmrsCallsign, String date) {
    FccStandIn.serve(
        FccStandIn.AMATEUR, TestLicenseFile.amateur().amateurLicense(1, "W1TST").date(date));
    FccStandIn.serve(
        FccStandIn.GMRS, TestLicenseFile.gmrs().gmrsLicense(2, gmrsCallsign).date(date));
  }

  /** The tests' own backend has the first import turned off. */
  private LicenseImportService serviceWithFirstImport(boolean importsWhenEmpty) {
    return new LicenseImportService(
        licenseImportLockRepository,
        licenseImporter,
        licenseRepository,
        stationSyncService,
        new FccLicenseSettings(FccStandIn.url(), importsWhenEmpty),
        applicationTaskExecutor);
  }
}
