package com.ncm.app.service.station;

import static com.ncm.TestLicenses.amateur;
import static com.ncm.TestLicenses.gmrs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;

import com.ncm.FccStandIn;
import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestStations;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.email.AdminNoticeService;
import com.ncm.app.service.license.LicenseImportService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@ExtendWith(OutputCaptureExtension.class)
class StationSyncServiceIntegrationTest extends IntegrationTest {

  private static final License LICENSE = amateur(5, "W1TST");

  /** Keeps the table from being empty, which would stop every update (AC19). */
  private static final License OTHER_LICENSE = amateur(99, "W1OTH");

  private final StationSyncService stationSyncService;
  private final StationImportService stationImportService;
  private final StationRecordService stationRecordService;
  private final LicenseImportService licenseImportService;
  private final StationRepository stationRepository;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private AdminNoticeService adminNoticeService;
  @MockitoSpyBean private StationUpdateService stationUpdateService;

  @Autowired
  StationSyncServiceIntegrationTest(
      StationSyncService stationSyncService,
      StationImportService stationImportService,
      StationRecordService stationRecordService,
      LicenseImportService licenseImportService,
      StationRepository stationRepository,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      JdbcTemplate jdbcTemplate) {
    this.stationSyncService = stationSyncService;
    this.stationImportService = stationImportService;
    this.stationRecordService = stationRecordService;
    this.licenseImportService = licenseImportService;
    this.stationRepository = stationRepository;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void createStation() throws Exception {
    FccStandIn.reset();
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testLicenses.save(OTHER_LICENSE);
    testLicenses.save(LICENSE);
    stationImportService.importStation("W1TST");
  }

  @AfterEach
  void deleteEverything() {
    testLicenses.awaitImportEnd();
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
    testStations.signEveryoneOut();
  }

  @Test
  void AC17_aChangedAddressIsCopiedAndLookedUp() {
    testLicenses.save(withStreet("1 New Street"));

    List<String> requests = requestsDuringSync();

    assertThat(requests).contains("/search/2/geocode/1 New Street, Lee's Summit, MO 64063.json");
    assertThat(station().getAddressHash()).isEqualTo(withStreet("1 New Street").addressHash());
  }

  @Test
  void AC17_aChangedNameIsCopiedWithoutALookup() {
    testLicenses.save(named("Alex"));

    assertThat(requestsDuringSync()).isEmpty();

    assertThat(station().getFirstName()).isEqualTo("Alex");
    assertThat(station().hasLocation()).isTrue();
  }

  @Test
  void AC17_anUnchangedStationCausesNoChangeAndNoLookup() {
    assertThat(requestsDuringSync()).isEmpty();

    assertThat(station().getVersion()).isZero();
  }

  @Test
  void AC17_aStationWithoutALocationIsLookedUpAgain() {
    createWithoutLocation(gmrs(6, "WRAA001"));

    stationSyncService.syncStations();

    assertThat(station(6).hasLocation()).isTrue();
  }

  @Test
  void AC17_aMissingWhat3WordsAddressIsLookedUpAgain() {
    jdbcTemplate.update("UPDATE station SET what3words = null");

    stationSyncService.syncStations();

    assertThat(station().getWhat3words()).isEqualTo("filled.count.soap");
  }

  @Test
  void AC17_withoutAWhat3WordsKeyAStationWithCoordinatesIsNotLookedUpAgain() {
    jdbcTemplate.update("UPDATE station SET what3words = null");
    testGeocoding.removeWhat3WordsKey();
    testLicenses.save(named("Alex"));

    assertThat(requestsDuringSync()).isEmpty();

    assertThat(station().getFirstName()).isEqualTo("Alex");
  }

  @Test
  void AC17_withoutAWhat3WordsKeyANewAddressAndAMissingLocationAreStillLookedUp() {
    createWithoutLocation(gmrs(6, "WRAA001"));
    jdbcTemplate.update("UPDATE station SET what3words = null");
    testGeocoding.removeWhat3WordsKey();
    testLicenses.save(withStreet("1 New Street"));

    stationSyncService.syncStations();

    assertThat(station().getAddressHash()).isEqualTo(withStreet("1 New Street").addressHash());
    assertThat(station(6).hasLocation()).isTrue();
  }

  @Test
  void AC17_aNameIsCopiedAlsoIfTheLocationIsStillMissing() {
    License license = gmrs(6, "WRAA001");
    createWithoutLocation(license);
    testLicenses.save(named(license, "Alex"));
    GeocodingStandIn.reset();

    stationSyncService.syncStations();

    assertThat(station(6).getFirstName()).isEqualTo("Alex");
    assertThat(station(6).hasLocation()).isFalse();
  }

  @Test
  void AC17_theUpdateRunsAfterEachImportAlsoAfterARefusedOne() {
    testLicenses.save(named("Alex"));

    runImport();

    assertThat(station().getFirstName()).isEqualTo("Alex");
  }

  @Test
  void AC18_aStationWithoutAnActiveLicenseIsDeactivatedAndSignedOut() {
    testLicenses.save(amateur(6, "W1TSU"));
    stationImportService.importStation("W1TSU");
    testStations.signIn("W1TST");
    testStations.signIn("W1TSU");
    testLicenses.delete(LICENSE);

    stationSyncService.syncStations();

    assertThat(station().isDeactivated()).isTrue();
    assertThat(testStations.callsignsWithTokens()).containsExactly("W1TSU");
  }

  @Test
  void AC18_aStationIsDeactivatedIfItsCallsignHasANewHolder() {
    testStations.signIn("W1TST");
    testLicenses.delete(LICENSE);
    testLicenses.save(amateur(9, "W1TST"));

    stationSyncService.syncStations();

    assertThat(station().isDeactivated()).isTrue();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
    assertThat(stationRepository.existsById(9L)).isFalse();
  }

  /** The new holder joined after the import, but before this update. */
  @Test
  void AC18_theNewHolderStaysSignedInWhenTheOldStationGetsAnotherCallsign() {
    joinAsNewHolder();

    stationSyncService.syncStations();

    assertThat(station().isDeactivated()).isFalse();
    assertThat(station().getCallsign()).isEqualTo("W1NEW");
    assertThat(station(9).isDeactivated()).isFalse();
    assertThat(testStations.callsignsWithTokens()).containsExactly("W1TST");
  }

  /** The new holder joined after this update chose which Stations to deactivate. */
  @Test
  void AC18_theNewHolderStaysSignedInWhenTheOldStationIsDeactivatedTwice() {
    joinAsNewHolder();

    stationRecordService.deactivateStation(5);

    assertThat(station().isDeactivated()).isTrue();
    assertThat(testStations.callsignsWithTokens()).containsExactly("W1TST");
  }

  @Test
  void AC18_itBecomesActiveAgainWithItsLicenseButTokensStayRevoked() {
    testStations.signIn("W1TST");
    testLicenses.delete(LICENSE);
    stationSyncService.syncStations();
    testLicenses.save(LICENSE);

    stationSyncService.syncStations();

    assertThat(station().isDeactivated()).isFalse();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  @Test
  void AC18_itStaysDeactivatedIfSomeoneElseHasTheCallsign() {
    testLicenses.delete(LICENSE);
    testLicenses.save(amateur(9, "W1TST"));
    stationImportService.importStation("W1TST");
    testLicenses.delete(amateur(9, "W1TST"));
    testLicenses.save(isDamaged(amateur(9, "W1TSU")));
    testLicenses.save(LICENSE);

    stationSyncService.syncStations();

    assertThat(station().isDeactivated()).isTrue();
    assertThat(station(9).isDeactivated()).isFalse();
  }

  @Test
  void AC18_aNewCallsignOnTheSameLicenseMovesToTheStationAndEndsTheOldTokens() {
    testStations.signIn("W1TST");
    testLicenses.save(amateur(5, "W1NEW"));

    stationSyncService.syncStations();

    assertThat(station().getCallsign()).isEqualTo("W1NEW");
    assertThat(station().isDeactivated()).isFalse();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  @Test
  void AC18_twoStationsCanExchangeTheirCallsigns() {
    testLicenses.save(amateur(7, "W1TSU"));
    stationImportService.importStation("W1TSU");
    testLicenses.delete(LICENSE);
    testLicenses.save(amateur(7, "W1TST"));
    testLicenses.save(amateur(5, "W1TSU"));

    stationSyncService.syncStations();

    assertThat(station(5).getCallsign()).isEqualTo("W1TSU");
    assertThat(station(7).getCallsign()).isEqualTo("W1TST");
    assertThat(stationRepository.findAll()).noneMatch(Station::isDeactivated);
  }

  @Test
  void AC19_aDamagedLicenseChangesNothing() {
    testStations.signIn("W1TST");
    testLicenses.save(isDamaged(LICENSE));

    assertThat(requestsDuringSync()).isEmpty();

    assertThat(station().getVersion()).isZero();
    assertThat(testStations.callsignsWithTokens()).containsExactly("W1TST");
  }

  @Test
  void AC19_anEmptyLicenseTableChangesNothing() {
    testLicenses.deleteAmateur();

    stationSyncService.syncStations();

    assertThat(station().isDeactivated()).isFalse();
  }

  @Test
  void AC20_nothingChangesIfTheNewAddressIsNotFoundAndItIsTriedAgain() {
    testLicenses.save(named(withStreet("1 New Street"), "Alex"));
    GeocodingStandIn.reset();

    assertThat(requestsDuringSync()).isNotEmpty();
    assertUnchanged();
    assertThat(requestsDuringSync()).as("tried again").isNotEmpty();
    assertUnchanged();

    testGeocoding.everythingIsFound();
    stationSyncService.syncStations();
    assertThat(station().getFirstName()).isEqualTo("Alex");
  }

  @Test
  void AC20_nothingChangesIfAPartOfTheLocationWouldBecomeEmpty() {
    testLicenses.save(named(withStreet("1 New Street"), "Alex"));
    GeocodingStandIn.reply(TestGeocoding.TO_WORDS, 500, "{}");

    stationSyncService.syncStations();

    assertUnchanged();
  }

  @Test
  void AC20_aNewAddressWithoutACountyIsSavedWithAnEmptyCounty() {
    testLicenses.save(named(withStreet("1 New Street"), "Alex"));
    testGeocoding.everythingIsFoundWithoutACounty();

    stationSyncService.syncStations();

    assertThat(station())
        .extracting("firstName", "county", "what3words")
        .containsExactly("Alex", null, "filled.count.soap");
    assertThat(station().hasLocation()).isTrue();
  }

  @Test
  void AC20_anUnchangedAddressKeepsItsCounty() {
    jdbcTemplate.update("UPDATE station SET what3words = null");
    testGeocoding.everythingIsFoundWithoutACounty();

    stationSyncService.syncStations();

    assertThat(station().getCounty()).isEqualTo("Jackson");
  }

  @Test
  void AC20_aMissingCrossStreetAloneDoesNotCount() {
    testLicenses.save(named(withStreet("1 New Street"), "Alex"));
    GeocodingStandIn.reply(TestGeocoding.NEAREST_CROSS_STREET, 500, "{}");

    stationSyncService.syncStations();

    assertThat(station().getFirstName()).isEqualTo("Alex");
  }

  @Test
  void AC20_oneFailingStationDoesNotStopTheOthers(CapturedOutput log) {
    testLicenses.save(gmrs(6, "WRAA001"));
    stationImportService.importStation("WRAA001");
    testLicenses.save(named(gmrs(6, "WRAA001"), "Alex"));
    testLicenses.save(named("Alex"));
    doThrow(new IllegalStateException("message with 220 SE Green St"))
        .when(stationUpdateService)
        .updateStation(argThat(license -> license.fccId() == 5));

    stationSyncService.syncStations();

    assertThat(station(6).getFirstName()).isEqualTo("Alex");
    assertUnchanged();
    assertThat(log)
        .contains("Update of the Stations done: 1 failed")
        .doesNotContain("W1TST", "220 SE Green St");
  }

  @Test
  void AC20_anErrorInTheUpdateDoesNotStopLaterImports() {
    doThrow(new IllegalStateException("test")).when(stationUpdateService).updateStation(any());

    runImport();

    assertThat(licenseImportService.startImport()).isTrue();
  }

  @Test
  void AC21_nothingChangesIfTheNewAddressHasOnlyAPoBox() {
    testLicenses.save(named(withStreet(null), "Alex"));

    assertThat(requestsDuringSync()).isEmpty();

    assertUnchanged();
  }

  @Test
  void AC21_aStationWithoutALocationIsUpdatedNormally() {
    createWithoutLocation(gmrs(6, "WRAA001"));
    testLicenses.save(named(TestLicenses.license(LicenseType.GMRS, 6, "WRAA001", null), "Alex"));

    assertThat(requestsDuringSync()).isEmpty();

    assertThat(station(6).getFirstName()).isEqualTo("Alex");
  }

  private void createWithoutLocation(License license) {
    GeocodingStandIn.reset();
    testLicenses.save(license);
    stationImportService.importStation(license.callsign());
    testGeocoding.everythingIsFound();
  }

  private void runImport() {
    assertThat(licenseImportService.startImport()).isTrue();
    testLicenses.awaitImportEnd();
  }

  private List<String> requestsDuringSync() {
    int before = GeocodingStandIn.requestedPaths().size();
    stationSyncService.syncStations();
    List<String> requests = GeocodingStandIn.requestedPaths();
    return requests.subList(before, requests.size());
  }

  private void assertUnchanged() {
    assertThat(station())
        .extracting("version", "firstName", "city", "county", "what3words")
        .containsExactly(0L, "Robin", "Lee's Summit", "Jackson", "filled.count.soap");
    assertThat(station().hasLocation()).isTrue();
  }

  /** License 5 gets another callsign, and the new license 9 has the old one. */
  private void joinAsNewHolder() {
    testLicenses.save(amateur(5, "W1NEW"));
    testLicenses.save(amateur(9, "W1TST"));
    stationImportService.importStation("W1TST");
    testStations.signIn("W1TST");
  }

  private Station station() {
    return station(LICENSE.fccId());
  }

  private Station station(long id) {
    return stationRepository.findById(id).orElseThrow();
  }

  private static License withStreet(String street) {
    return TestLicenses.license(LicenseType.AMATEUR, 5, "W1TST", street);
  }

  private static License named(String firstName) {
    return named(LICENSE, firstName);
  }

  private static License named(License license, String firstName) {
    return new License(
        license.type(),
        license.fccId(),
        license.callsign(),
        license.entityName(),
        firstName,
        license.lastName(),
        license.street(),
        license.city(),
        license.state(),
        license.zip(),
        license.frn(),
        false);
  }

  /** The importer leaves everything else empty. */
  private static License isDamaged(License license) {
    return new License(
        license.type(),
        license.fccId(),
        license.callsign(),
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        true);
  }
}
