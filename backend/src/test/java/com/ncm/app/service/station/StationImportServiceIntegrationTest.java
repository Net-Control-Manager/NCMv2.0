package com.ncm.app.service.station;

import static com.ncm.TestLicenses.amateur;
import static com.ncm.TestLicenses.gmrs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestStations;
import com.ncm.TestSystemErrors;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

class StationImportServiceIntegrationTest extends IntegrationTest {

  private final StationImportService stationImportService;
  private final StationRecordService stationRecordService;
  private final StationRepository stationRepository;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestSystemErrors testSystemErrors;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  @Autowired
  StationImportServiceIntegrationTest(
      StationImportService stationImportService,
      StationRecordService stationRecordService,
      StationRepository stationRepository,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestSystemErrors testSystemErrors,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.stationImportService = stationImportService;
    this.stationRecordService = stationRecordService;
    this.stationRepository = stationRepository;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testSystemErrors = testSystemErrors;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void setKeys() throws Exception {
    // Another test class may have left some about the same callsigns.
    testSystemErrors.deleteAll();
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
  }

  @AfterEach
  void deleteEverything() {
    testSystemErrors.deleteAll();
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
    testStations.signEveryoneOut();
  }

  @Test
  void AC13_createsTheStationFromTheLicenseWithItsLocation() {
    testLicenses.save(amateur(5, "W1TST"));

    StationResponse created = stationImportService.importStation(" w1tst ");

    assertThat(created).isEqualTo(new StationResponse(5, "W1TST", "Robin", "Example", false));
    Station station = station(5);
    assertThat(station)
        .extracting("licenseType", "city", "state", "zip", "country", "county")
        .containsExactly(LicenseType.AMATEUR, "Lee's Summit", "MO", "640630001", "US", "Jackson");
    assertThat(station.getWhat3words()).isEqualTo("filled.count.soap");
    assertThat(station.getGridSquare()).isEqualTo("EM28TV");
    assertThat(GeocodingStandIn.requestedPaths())
        .contains("/search/2/geocode/220 SE Green St, Lee's Summit, MO 64063.json");
  }

  @Test
  void AC13_storesTheLongitudeAsXAndTheLatitudeAsY() {
    testLicenses.save(amateur(5, "W1TST"));

    stationImportService.importStation("W1TST");

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT ST_X(lat_long::geometry) || ' ' || ST_Y(lat_long::geometry) FROM station",
                String.class))
        .isEqualTo("-94.3781 38.9142");
    assertThat(station(5).getLatLong().getY()).isEqualTo(38.9142);
  }

  @Test
  void AC13_aGmrsLicenseGivesAGmrsStation() {
    testLicenses.save(gmrs(6, "WRAA001"));

    stationImportService.importStation("WRAA001");

    assertThat(station(6).getLicenseType()).isEqualTo(LicenseType.GMRS);
  }

  @Test
  void AC13_theNameOfAClubIsItsFirstName() {
    testLicenses.save(
        new License(
            LicenseType.AMATEUR,
            5,
            "W1TST",
            "Test Radio Club",
            null,
            null,
            "220 SE Green St",
            "Lee's Summit",
            "MO",
            "64063",
            "0001234567",
            false));

    StationResponse club = stationImportService.importStation("W1TST");

    assertThat(club.firstName()).isEqualTo("Test Radio Club");
    assertThat(club.lastName()).isNull();
  }

  @Test
  void AC14_anExistingStationIsReturnedUnchangedWithoutALookup() {
    testLicenses.save(amateur(5, "W1TST"));
    stationImportService.importStation("W1TST");
    int requests = GeocodingStandIn.requestedPaths().size();
    testLicenses.save(TestLicenses.license(LicenseType.AMATEUR, 5, "W1TST", null));

    StationResponse again = stationImportService.importStation("W1TST");

    assertThat(again).isEqualTo(new StationResponse(5, "W1TST", "Robin", "Example", false));
    assertThat(station(5).getVersion()).isZero();
    assertThat(GeocodingStandIn.requestedPaths()).hasSize(requests);
  }

  @Test
  void AC14_aNewHolderGetsANewStationAndTheOldOneIsDeactivated() {
    importThenReplaceLicense(amateur(5, "W1TST"), amateur(9, "W1TST"));

    StationResponse created = stationImportService.importStation("W1TST");

    assertThat(created.id()).isEqualTo(9);
    assertThat(station(5).isDeactivated()).isTrue();
    assertThat(station(9).isDeactivated()).isFalse();
  }

  @Test
  void AC18_theTokensOfTheOldHolderEnd() {
    importThenReplaceLicense(amateur(5, "W1TST"), amateur(9, "W1TST"));
    testStations.signIn("W1TST");
    testStations.signIn("W1TSU");

    stationImportService.importStation("W1TST");

    assertThat(testStations.callsignsWithTokens()).containsExactly("W1TSU");
  }

  @Test
  void AC14_anOlderLicenseIsIgnored() {
    importThenReplaceLicense(amateur(9, "W1TST"), amateur(5, "W1TST"));

    StationResponse existing = stationImportService.importStation("W1TST");

    assertThat(existing.id()).isEqualTo(9);
    assertThat(stationRepository.count()).isEqualTo(1);
    assertThat(station(9).isDeactivated()).isFalse();
  }

  @Test
  void AC18_aDeactivatedStationBecomesActiveAgainWithItsLicense() {
    testLicenses.save(amateur(5, "W1TST"));
    stationImportService.importStation("W1TST");
    jdbcTemplate.update("UPDATE station SET is_deactivated = true");

    assertThat(stationImportService.importStation("W1TST").id()).isEqualTo(5);

    assertThat(station(5).isDeactivated()).isFalse();
  }

  @Test
  void AC18_aNewCallsignOnTheSameLicenseEndsTheTokensOfTheOldOne() {
    importThenReplaceLicense(amateur(5, "W1TST"), amateur(5, "W1TSU"));
    testStations.signIn("W1TST");

    assertThat(stationImportService.importStation("W1TSU").id()).isEqualTo(5);

    assertThat(station(5).getCallsign()).isEqualTo("W1TSU");
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  /** Also when both deactivate the Station of an earlier holder. */
  @Test
  void AC14_requestsAtTheSameMomentGiveOneStation() {
    importThenReplaceLicense(amateur(5, "W1TST"), amateur(9, "W1TST"));

    List<StationResponse> stations = importAtTheSameMoment("W1TST", 8);

    assertThat(stations).hasSize(8).allSatisfy(one -> assertThat(one.id()).isEqualTo(9));
    assertThat(stationRepository.count()).isEqualTo(2);
  }

  @ParameterizedTest
  @ValueSource(strings = {"EMCOMM", "W1", "", "W1TST/P"})
  void AC15_anInvalidCallsignIsRefused(String callsign) {
    assertRefused(callsign, "INVALID_CALLSIGN");
  }

  @Test
  void AC15_aCallsignWithoutAnActiveLicenseIsRefused() {
    assertRefused("W1TST", "NO_ACTIVE_LICENSE");
  }

  @Test
  void AC15_aDamagedLicenseIsRefused() {
    testLicenses.save(
        new License(
            LicenseType.GMRS, 6, "WRAA001", null, null, null, null, null, null, null, null, true));

    assertRefused("WRAA001", "LICENSE_DAMAGED");
  }

  /** The FCC does have an Active license, so "no active license" would be wrong. */
  @Test
  void AC15_aLicenseThatWasNotImportedBecauseItCannotBeReadIsRefusedAsDamaged() {
    jdbcTemplate.update("INSERT INTO unreadable_license VALUES ('GMRS', 6, 'WRAA001')");

    assertRefused("WRAA001", "LICENSE_DAMAGED");
    assertThat(testSystemErrors.about("WRAA001"))
        .containsExactly("LICENSE_UNUSABLE: The FCC's data for this license can't be read.");
    assertRefused("WRAA002", "NO_ACTIVE_LICENSE");
  }

  /** An import can finish while the address is looked up. */
  @Test
  void AC15_aLicenseThatEndedDuringTheLookupIsRefused() {
    assertThatThrownBy(
            () -> stationRecordService.createStation(amateur(5, "W1TST"), LocationDto.UNKNOWN))
        .isInstanceOfSatisfying(
            BusinessRuleException.class,
            exception -> assertThat(exception.getCode()).isEqualTo("NO_ACTIVE_LICENSE"));
    assertThat(stationRepository.count()).isZero();
  }

  @Test
  void AC14_aLicenseWithANewHolderSinceTheLookupIsRefused() {
    testLicenses.save(amateur(9, "W1TST"));

    assertThatThrownBy(
            () -> stationRecordService.createStation(amateur(5, "W1TST"), LocationDto.UNKNOWN))
        .isInstanceOf(ConflictException.class);
    assertThat(stationRepository.count()).isZero();
  }

  @Test
  void AC16_aNewStationIsCreatedWithoutALocationIfGeocodingFails() {
    testLicenses.save(amateur(5, "W1TST"));
    GeocodingStandIn.reset();

    StationResponse created = stationImportService.importStation("W1TST");

    assertThat(created.isLocationMissing()).isTrue();
    Station station = station(5);
    assertThat(station.getCity()).isEqualTo("Lee's Summit");
    assertThat(station)
        .extracting("latLong", "county", "gridSquare", "what3words")
        .containsOnlyNulls();
  }

  @Test
  void A27_AC22_aFailedAddressLookupIsRecordedWithTheStationOnly() {
    testLicenses.save(amateur(5, "W1TST"));
    GeocodingStandIn.reset();

    stationImportService.importStation("W1TST");

    assertThat(testSystemErrors.about("W1TST"))
        .singleElement()
        .asString()
        .startsWith("ADDRESS_LOOKUP_FAILED: The address");
  }

  @Test
  void AC16_aNewStationIsCreatedAlsoIfTheKeysCannotBeRead() {
    testLicenses.save(amateur(5, "W1TST"));
    testGeocoding.makeKeysUnreadable();

    assertThat(stationImportService.importStation("W1TST").isLocationMissing()).isTrue();
  }

  @Test
  void AC16_aNewStationKeepsWhatWasFound() {
    testLicenses.save(amateur(5, "W1TST"));
    GeocodingStandIn.reply(TestGeocoding.TO_WORDS, 500, "{}");

    assertThat(stationImportService.importStation("W1TST").isLocationMissing()).isFalse();

    assertThat(station(5).getCounty()).isEqualTo("Jackson");
    assertThat(station(5).getWhat3words()).isNull();
  }

  @Test
  void AC16_aPoBoxIsNotLookedUp() {
    testLicenses.save(TestLicenses.license(LicenseType.AMATEUR, 5, "W1TST", null));

    assertThat(stationImportService.importStation("W1TST").isLocationMissing()).isTrue();

    assertThat(GeocodingStandIn.requestedPaths()).isEmpty();
  }

  @Test
  void refusesToRunInATransaction() {
    assertThatThrownBy(() ->
            transactionTemplate.executeWithoutResult(
                status -> stationImportService.importStation("W1TST")))
        .isInstanceOf(IllegalTransactionStateException.class);
  }

  private void importThenReplaceLicense(License first, License second) {
    testLicenses.save(first);
    stationImportService.importStation(first.callsign());
    testLicenses.delete(first);
    testLicenses.save(second);
  }

  private List<StationResponse> importAtTheSameMoment(String callsign, int requests) {
    CountDownLatch start = new CountDownLatch(1);
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      List<CompletableFuture<StationResponse>> results =
          Stream.generate(() ->
                  CompletableFuture.supplyAsync(
                      () -> {
                        awaitStart(start);
                        return stationImportService.importStation(callsign);
                      },
                      threads))
              .limit(requests)
              .toList();
      start.countDown();
      return results.stream().map(CompletableFuture::join).toList();
    }
  }

  private static void awaitStart(CountDownLatch start) {
    try {
      start.await();
    } catch (InterruptedException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private void assertRefused(String callsign, String code) {
    assertThatThrownBy(() -> stationImportService.importStation(callsign))
        .isInstanceOfSatisfying(
            BusinessRuleException.class,
            exception -> assertThat(exception.getCode()).isEqualTo(code));
    assertThat(stationRepository.count()).isZero();
  }

  private Station station(long id) {
    return stationRepository.findById(id).orElseThrow();
  }
}
