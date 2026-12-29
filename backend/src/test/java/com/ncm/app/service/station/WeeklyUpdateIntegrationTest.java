package com.ncm.app.service.station;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.ncm.FccStandIn;
import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenseFile;
import com.ncm.TestLicenses;
import com.ncm.TestStations;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.email.AdminNoticeService;
import com.ncm.app.service.license.LicenseImportService;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** The whole way of a license: from the FCC's file to its Station, and one week later again. */
@ExtendWith(OutputCaptureExtension.class)
class WeeklyUpdateIntegrationTest extends IntegrationTest {

  private static final int CITY = 17;

  private final LicenseImportService licenseImportService;
  private final StationImportService stationImportService;
  private final StationRepository stationRepository;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;

  @MockitoBean private AdminNoticeService adminNoticeService;

  @Autowired
  WeeklyUpdateIntegrationTest(
      LicenseImportService licenseImportService,
      StationImportService stationImportService,
      StationRepository stationRepository,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding) {
    this.licenseImportService = licenseImportService;
    this.stationImportService = stationImportService;
    this.stationRepository = stationRepository;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
  }

  @BeforeEach
  void setKeys() throws Exception {
    FccStandIn.reset();
    testLicenses.awaitImportEnd();
    testLicenses.deleteAll();
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
  }

  @AfterEach
  void deleteEverything() {
    FccStandIn.reset();
    testLicenses.awaitImportEnd();
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
  }

  @Test
  void AC17_aChangedLicenseInTheFccsFileReachesItsStation(CapturedOutput log) {
    importFiles("Sun Dec 27 12:05:54 EST 2026", "Testville");
    stationImportService.importStation("W1TST");
    assertThat(station().getCity()).isEqualTo("Testville");

    importFiles("Sun Jan  3 12:05:54 EST 2027", "Newville");

    assertThat(station().getCity()).isEqualTo("Newville");
    verifyNoInteractions(adminNoticeService);
    assertNoPersonalData(log);
  }

  @Test
  void AC20_AC22_aChangeWithoutALocationIsAbortedAndAdminsAreTold(CapturedOutput log) {
    importFiles("Sun Dec 27 12:05:54 EST 2026", "Testville");
    stationImportService.importStation("W1TST");
    GeocodingStandIn.reset();

    importFiles("Sun Jan  3 12:05:54 EST 2027", "Newville");

    assertThat(station().getCity()).isEqualTo("Testville");
    verify(adminNoticeService).sendToAdmins(eq("station-updates-failed"), any(Map.class));
    assertNoPersonalData(log);
  }

  private void importFiles(String date, String city) {
    Map<Integer, String> holder = TestLicenseFile.holderFields(5, "W1TST");
    holder.put(CITY, city);
    FccStandIn.serve(
        FccStandIn.AMATEUR,
        TestLicenseFile.amateur()
            .row(TestLicenseFile.LICENSES, TestLicenseFile.licenseRow(5, "W1TST", "A", "HA"))
            .row(TestLicenseFile.HOLDERS, TestLicenseFile.row(30, holder))
            .row(TestLicenseFile.AMATEUR_DETAILS, TestLicenseFile.amateurDetailsRow(5, "W1TST"))
            .date(date));
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs().gmrsLicense(6, "WRAA001").date(date));
    assertThat(licenseImportService.startImport()).isTrue();
    testLicenses.awaitImportEnd();
  }

  private Station station() {
    return stationRepository.findById(5L).orElseThrow();
  }

  private static void assertNoPersonalData(CapturedOutput log) {
    assertThat(log)
        .contains("Update of the Stations done")
        .doesNotContain(
            "W1TST",
            "Robin",
            "Test \"Road",
            "Testville",
            "Newville",
            "64063",
            "38.9142",
            "94.3781",
            TestGeocoding.KEY);
  }
}
