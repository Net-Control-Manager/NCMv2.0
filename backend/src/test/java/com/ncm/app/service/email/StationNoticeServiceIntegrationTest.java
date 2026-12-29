package com.ncm.app.service.email;

import static com.ncm.TestLicenses.amateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestStations;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.station.StationImportService;
import com.ncm.app.service.station.StationNoticeService;
import com.ncm.app.service.station.StationSyncService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** The emails about Stations, from the services that cause them. SMTP2Go is a mock. */
class StationNoticeServiceIntegrationTest extends IntegrationTest {

  private static final String STREET = "220 SE Green St";

  private final String email = UUID.randomUUID() + "@example.com";

  private long nextId = 100;

  private final StationImportService stationImportService;
  private final StationSyncService stationSyncService;
  private final StationNoticeService stationNoticeService;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestAdmins testAdmins;
  private final TestEmailKeys testEmailKeys;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  StationNoticeServiceIntegrationTest(
      StationImportService stationImportService,
      StationSyncService stationSyncService,
      StationNoticeService stationNoticeService,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestAdmins testAdmins,
      TestEmailKeys testEmailKeys,
      JdbcTemplate jdbcTemplate) {
    this.stationImportService = stationImportService;
    this.stationSyncService = stationSyncService;
    this.stationNoticeService = stationNoticeService;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testAdmins = testAdmins;
    this.testEmailKeys = testEmailKeys;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void setKeys() throws Exception {
    testEmailKeys.set();
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testAdmins.addWithCompletedSetup("a-" + email, "password-for-tests");
    testAdmins.addWithCompletedSetup("b-" + email, "password-for-tests");
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @AfterEach
  void deleteEverything() {
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
  }

  @Test
  void AC22_everyAdminGetsOneEmailWithTheCallsignsAndReasons() {
    createStations("W1TSA", "W1TSB", "W1TSC");
    testLicenses.save(TestLicenses.license(LicenseType.AMATEUR, 100, "W1TSA", null));
    testLicenses.save(TestLicenses.license(LicenseType.AMATEUR, 101, "W1TSB", "1 Lost Road"));
    GeocodingStandIn.reply(TestGeocoding.SEARCH, 200, "{\"results\": []}");

    stationSyncService.syncStations();

    assertThat(emailsTo("a-" + email)).hasSize(1);
    OutgoingEmail sent = emailsTo("b-" + email).getFirst();
    assertThat(sent.body().subject()).endsWith("updated: 2");
    assertThat(sent.body().textBody())
        .contains(
            "- W1TSA: The new address has only a PO box.", "- W1TSB: The address wasn't found.")
        .doesNotContain("W1TSC", "isn't complete");
    assertThat(sent.body().htmlBody()).contains("<li>W1TSB: The address wasn&#39;t found.</li>");
    assertNoLocation(sent);
  }

  @Test
  void AC22_aStationStaysOnTheListEachWeekUntilItIsSolved() {
    createStations("W1TSA");
    testLicenses.save(TestLicenses.license(LicenseType.AMATEUR, 100, "W1TSA", "1 Lost Road"));
    GeocodingStandIn.reset();

    stationSyncService.syncStations();
    stationSyncService.syncStations();
    assertThat(emailsTo("a-" + email)).hasSize(2);

    testGeocoding.everythingIsFound();
    clearInvocations(smtp2GoClient);
    stationSyncService.syncStations();
    assertThat(emailsTo("a-" + email)).isEmpty();
  }

  @Test
  void AC22_aStationThatStillHasNoLocationIsListedButNotAMissingWhat3WordsAddress() {
    createStations("W1TSA", "W1TSB");
    jdbcTemplate.update("UPDATE station SET lat_long = null WHERE callsign = 'W1TSA'");
    jdbcTemplate.update("UPDATE station SET what3words = null WHERE callsign = 'W1TSB'");
    GeocodingStandIn.reset();

    stationSyncService.syncStations();

    assertThat(textTo("a-" + email)).contains("W1TSA").doesNotContain("W1TSB");
  }

  @Test
  void AC22_noFailuresMeansNoEmail() {
    createStations("W1TSA");

    stationSyncService.syncStations();

    assertThat(emailsTo("a-" + email)).isEmpty();
  }

  @Test
  void AC22_aVeryLongListIsShortened() {
    addStationsWithoutLocation(501);

    stationSyncService.syncStations();

    assertThat(textTo("a-" + email)).contains("501 of them", "- KA0AAA:", "it isn't complete");
    assertThat(textTo("a-" + email).lines().filter(line -> line.startsWith("- "))).hasSize(500);
  }

  @Test
  void AC23_everyAdminGetsOneEmailWithTheNewStationsWithoutALocation() {
    createStations("W1TSA");
    GeocodingStandIn.reset();
    createStations("W1TSB", "W1TSC");

    stationNoticeService.sendNewStationsWithoutLocation();

    assertThat(emailsTo("a-" + email)).hasSize(1);
    OutgoingEmail sent = emailsTo("b-" + email).getFirst();
    assertThat(sent.body().textBody())
        .contains("- W1TSB\n- W1TSC\n")
        .doesNotContain("W1TSA", "follows");
    assertNoLocation(sent);
  }

  @Test
  void AC23_aStationIsListedOnlyOnce() {
    GeocodingStandIn.reset();
    createStations("W1TSA");
    stationNoticeService.sendNewStationsWithoutLocation();
    assertThat(textTo("a-" + email)).contains("W1TSA");
    clearInvocations(smtp2GoClient);

    stationNoticeService.sendNewStationsWithoutLocation();

    assertThat(emailsTo("a-" + email)).isEmpty();
  }

  @Test
  void AC23_aStationIsListedAgainIfNoAdminGotTheEmail() {
    GeocodingStandIn.reset();
    createStations("W1TSA");
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("refused"));
    stationNoticeService.sendNewStationsWithoutLocation();
    clearInvocations(smtp2GoClient);
    doReturn("smtp2go-1").when(smtp2GoClient).send(any(), any());

    stationNoticeService.sendNewStationsWithoutLocation();

    assertThat(textTo("a-" + email)).contains("W1TSA");
  }

  @Test
  void AC23_aStationWithOnlyAPoBoxOrWithALocationSinceThenIsNotListed() {
    testLicenses.save(TestLicenses.license(LicenseType.AMATEUR, 5, "W1TST", null));
    stationImportService.importStation("W1TST");
    GeocodingStandIn.reset();
    createStations("W1TSA");
    testGeocoding.everythingIsFound();
    stationSyncService.syncStations();

    stationNoticeService.sendNewStationsWithoutLocation();

    assertThat(emailsTo("a-" + email)).isEmpty();
  }

  @Test
  void AC23_theRestOfAVeryLongListFollowsInTheNextEmail() {
    addStationsWithoutLocation(501);

    stationNoticeService.sendNewStationsWithoutLocation();
    assertThat(textTo("a-" + email)).contains("KA0AAA", "The rest follows");
    clearInvocations(smtp2GoClient);
    stationNoticeService.sendNewStationsWithoutLocation();

    assertThat(textTo("a-" + email).lines().filter(line -> line.startsWith("- "))).hasSize(1);
  }

  /** With the IDs 100, 101 and so on. The first ones have a location, until a test changes that. */
  private void createStations(String... callsigns) {
    for (String callsign : callsigns) {
      testLicenses.save(amateur(nextId++, callsign));
      stationImportService.importStation(callsign);
    }
  }

  /** From KA0AAA on, each with a license. The stand-in finds nothing. */
  private void addStationsWithoutLocation(int stations) {
    GeocodingStandIn.reset();
    for (int number = 0; number < stations; number++) {
      String callsign = "KA0A%c%c".formatted('A' + number / 26, 'A' + number % 26);
      testLicenses.save(amateur(1000 + number, callsign));
      stationImportService.importStation(callsign);
    }
  }

  private static void assertNoLocation(OutgoingEmail sent) {
    assertThat(sent.body().textBody() + sent.body().htmlBody())
        .doesNotContain(STREET, "Lost Road", "Lee's Summit", "38.9", "-94.3", "filled.count");
  }

  private String textTo(String address) {
    return emailsTo(address).getFirst().body().textBody();
  }

  private List<OutgoingEmail> emailsTo(String address) {
    ArgumentCaptor<OutgoingEmail> emails = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, atLeast(0)).send(any(), emails.capture());
    return emails.getAllValues().stream()
        .filter(sent -> sent.details().to().contains(address))
        .toList();
  }
}
