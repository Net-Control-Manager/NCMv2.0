package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestLicenses.amateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.exception.BusinessRuleException;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** A licensee gets a new callsign with a new license (spec A2.6 AC1 to AC4). */
class StationReplacementIntegrationTest extends IntegrationTest {

  private static final String ADDRESS = "220 SE Green St";
  private static final long OLD = 5;
  private static final long NEW = 7;
  private static final long NEWEST = 9;

  private final MockMvc mockMvc;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final StationImportService stationImportService;
  private final StationSyncService stationSyncService;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private Cookie login;

  @Autowired
  StationReplacementIntegrationTest(
      MockMvc mockMvc,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestUsers testUsers,
      TestLogin testLogin,
      StationImportService stationImportService,
      StationSyncService stationSyncService,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.stationImportService = stationImportService;
    this.stationSyncService = stationSyncService;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void addLicenseAndUser() throws Exception {
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testLicenses.save(amateur(OLD, "W1OLD"));
    login = newLogin();
  }

  @AfterEach
  void deleteEverything() {
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
    jdbcTemplate.update("DELETE FROM login_attempt");
  }

  @Test
  void AC1_theClaimMovesToTheNewStationWithTheDetails() throws Exception {
    claimed(login, "W1OLD");
    addDetails(OLD);
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");

    claimed(login, "W1NEW");

    assertOnlyStation(login, "W1NEW");
    assertThat(details(NEW))
        .containsEntry("email", "a@example.com")
        .containsEntry("phone_number", "+1 402-555-0100")
        .containsEntry("credentials", "EMT")
        .containsEntry("district", "D5")
        .containsEntry("changed_first_name", "Bob")
        .containsEntry("changed_last_name", "Tester");
    assertThat(details(OLD).values()).containsOnlyNulls();
    assertThat(replacementOf(OLD)).isEqualTo(NEW);
  }

  @Test
  void AC1_anotherLicenseeOrAnotherPreviousCallsignReplacesNothing() throws Exception {
    claimed(login, "W1OLD");
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");
    jdbcTemplate.update("UPDATE amateur_license SET frn = '0007654321' WHERE fcc_id = ?", NEW);
    testLicenses.save(amateur(NEWEST, "W1ABC"), "W1XYZ");

    assertCode(claim(login, "W1NEW"), 422, "STATION_KIND_TAKEN");
    assertCode(claim(login, "W1ABC"), 422, "STATION_KIND_TAKEN");
    assertOnlyStation(login, "W1OLD");
    assertThat(replacementOf(OLD)).isNull();
  }

  @Test
  void AC1_unknownLicenseesAreNeverTheSame() throws Exception {
    claimed(login, "W1OLD");
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");
    jdbcTemplate.update("UPDATE station SET frn = NULL");
    jdbcTemplate.update("UPDATE amateur_license SET frn = NULL");

    assertCode(claim(login, "W1NEW"), 422, "STATION_KIND_TAKEN");
  }

  @Test
  void AC2_overSeveralChangesEachOldStationLeadsToTheCurrentOne() throws Exception {
    claimed(login, "W1OLD");
    addDetails(OLD);
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");
    claimed(login, "W1NEW");
    replaceLicense(NEW, NEWEST, "W1TOP", "W1NEW");
    claimed(login, "W1TOP");

    assertThat(replacementOf(OLD)).isEqualTo(NEW);
    assertThat(replacementOf(NEW)).isEqualTo(NEWEST);
    assertThat(details(NEWEST)).containsEntry("credentials", "EMT");
    assertOnlyStation(login, "W1TOP");
    assertThat(stationImportService.importStation("W1OLD").id()).isEqualTo(NEWEST);
  }

  /** Each license names the other's callsign, so the links could form a loop. */
  @Test
  void AC2_returningToAnEarlierCallsignMakesNoLoop() throws Exception {
    claimed(login, "W1OLD");
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");
    claimed(login, "W1NEW");
    replaceLicense(NEW, NEWEST, "W1OLD", "W1NEW");
    claimed(login, "W1OLD");

    assertThat(replacementOf(OLD)).isEqualTo(NEW);
    assertThat(replacementOf(NEW)).isEqualTo(NEWEST);
    assertThat(replacementOf(NEWEST)).isNull();
    assertThat(stationImportService.importStation("W1OLD").id()).isEqualTo(NEWEST);
    assertThat(stationImportService.importStation("W1NEW").id()).isEqualTo(NEWEST);
  }

  @Test
  void AC3_theOldCallsignFindsTheNewStationUntilAnotherLicenseHasIt() throws Exception {
    replaced();
    assertCode(claim(newLogin(), "W1OLD"), 409, "STATION_CLAIMED");
    assertThat(stationImportService.importStation(" w1old ").callsign()).isEqualTo("W1NEW");

    testLicenses.save(amateur(NEWEST, "W1OLD"));

    assertThat(stationImportService.importStation("W1OLD").id()).isEqualTo(NEWEST);
    claimed(newLogin(), "W1OLD");
    assertOnlyStation(login, "W1NEW");
  }

  /** A license that can't be read is active too. */
  @Test
  void AC3_anUnreadableLicenseWithTheOldCallsignCountsAsAnother() throws Exception {
    replaced();
    jdbcTemplate.update("INSERT INTO unreadable_license VALUES ('AMATEUR', 9, 'W1OLD')");

    assertNotImported("W1OLD", "LICENSE_DAMAGED");
  }

  @Test
  void AC3_ifTheNewLicenseEndsTheOldCallsignFindsNobody() throws Exception {
    replaced();
    replaceLicense(NEW, NEWEST, "W1NEW", null);

    assertNotImported("W1OLD", "NO_ACTIVE_LICENSE");
  }

  /** The FCC normally cancels the old license, but not always. */
  @Test
  void AC3_aReplacedStationStaysDeactivatedAlsoIfItsLicenseIsStillActive() throws Exception {
    claimed(login, "W1OLD");
    testLicenses.save(amateur(NEW, "W1NEW"), "W1OLD");
    claimed(login, "W1NEW");

    stationSyncService.syncStations();

    assertThat(isDeactivated(OLD)).isTrue();
    assertThat(isDeactivated(NEW)).isFalse();
    assertThat(stationImportService.importStation("W1OLD").id()).isEqualTo(NEW);
  }

  @Test
  void AC4_aStationThatNobodyHadClaimedIsLinkedAndItsSignInsEnd() throws Exception {
    stationImportService.importStation("W1OLD");
    testStations.signIn("W1OLD");
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");

    claimed(login, "W1NEW");

    assertThat(replacementOf(OLD)).isEqualTo(NEW);
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  @Test
  void AC4_theStationOfAnotherUserStaysWithThemAndTheClaimIsRefused() throws Exception {
    Cookie other = newLogin();
    claimed(other, "W1OLD");
    addDetails(OLD);
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");

    assertCode(claim(login, "W1NEW"), 409, "PREVIOUS_STATION_CLAIMED");

    assertOnlyStation(other, "W1OLD");
    getStations(login).andExpect(jsonPath("$.length()").value(0));
    assertThat(details(OLD)).containsEntry("email", "a@example.com");
    assertThat(details(NEW).values()).containsOnlyNulls();
    assertThat(replacementOf(OLD)).isNull();
  }

  /** The other User's claim has locked the old Station, but isn't finished. */
  @Test
  void AC4_aClaimOfTheOldStationAtTheSameMomentIsNotOverlooked() throws Exception {
    AccountName other = newUser();
    stationImportService.importStation("W1OLD");
    testLicenses.save(amateur(NEW, "W1NEW"), "W1OLD");
    stationImportService.importStation("W1NEW");

    CompletableFuture<ResultActions> claim =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.queryForList("SELECT id FROM station WHERE id = ? FOR UPDATE", OLD);
          CompletableFuture<ResultActions> request =
              CompletableFuture.supplyAsync(() -> claimUnchecked(login, "W1NEW"));
          testStations.awaitAWaitingLock();
          testStations.claim(other, OLD);
          return request;
        });

    assertCode(claim.join(), 409, "PREVIOUS_STATION_CLAIMED");
    assertThat(replacementOf(OLD)).isNull();
  }

  /**
   * Both claims need both Stations. While they wait for the old one, neither may hold the new one:
   * someone who has the old one and wants the new one would wait forever.
   */
  @Test
  void AC1_twoClaimsOfTheSameTwoStationsLockTheOlderOneFirst() throws Exception {
    Cookie other = newLogin();
    stationImportService.importStation("W1OLD");
    testLicenses.save(amateur(NEW, "W1NEW"), "W1OLD");
    stationImportService.importStation("W1NEW");

    List<CompletableFuture<Integer>> claims =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.queryForList("SELECT id FROM station WHERE id = ? FOR UPDATE", OLD);
          List<CompletableFuture<Integer>> requests =
              Stream.of(login, other)
                  .map(cookie ->
                      CompletableFuture.supplyAsync(() ->
                          claimUnchecked(cookie, "W1NEW").andReturn().getResponse().getStatus()))
                  .toList();
          testStations.awaitWaitingLocks(2);
          jdbcTemplate.queryForList("SELECT id FROM station WHERE id = ? FOR UPDATE NOWAIT", NEW);
          return requests;
        });

    assertThat(claims.stream().map(CompletableFuture::join)).containsExactlyInAnyOrder(201, 409);
    assertThat(replacementOf(OLD)).isEqualTo(NEW);
  }

  /** W1NEW belongs to the logged-in User and has replaced W1OLD. */
  private void replaced() throws Exception {
    claimed(login, "W1OLD");
    replaceLicense(OLD, NEW, "W1NEW", "W1OLD");
    claimed(login, "W1NEW");
  }

  private void replaceLicense(long oldId, long newId, String callsign, String previousCallsign) {
    jdbcTemplate.update("DELETE FROM amateur_license WHERE fcc_id = ?", oldId);
    testLicenses.save(amateur(newId, callsign), previousCallsign);
    stationSyncService.syncStations();
  }

  private AccountName newUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private Cookie newLogin() throws Exception {
    return testLogin.signIn(newUser());
  }

  private void claimed(Cookie cookie, String callsign) throws Exception {
    claim(cookie, callsign).andExpect(status().isCreated());
  }

  private ResultActions claim(Cookie cookie, String callsign) throws Exception {
    return mockMvc.perform(
        post("/api/v1/account/stations")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"callsign\": \"" + callsign + "\", \"address\": \"" + ADDRESS + "\"}")
            .cookie(cookie)
            .with(csrfToken()));
  }

  private ResultActions claimUnchecked(Cookie cookie, String callsign) {
    try {
      return claim(cookie, callsign);
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static void assertCode(ResultActions answer, int status, String code) throws Exception {
    answer.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
  }

  private void assertNotImported(String callsign, String code) {
    assertThatThrownBy(() -> stationImportService.importStation(callsign))
        .isInstanceOfSatisfying(
            BusinessRuleException.class,
            exception -> assertThat(exception.getCode()).isEqualTo(code));
  }

  private void assertOnlyStation(Cookie cookie, String callsign) throws Exception {
    getStations(cookie)
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].callsign").value(callsign));
  }

  private ResultActions getStations(Cookie cookie) throws Exception {
    return mockMvc
        .perform(get("/api/v1/account/stations").cookie(cookie))
        .andExpect(status().isOk());
  }

  private void addDetails(long id) {
    jdbcTemplate.update(
        "UPDATE station SET email = 'a@example.com', phone_number = '+1 402-555-0100',"
            + " credentials = 'EMT', district = 'D5', changed_first_name = 'Bob',"
            + " changed_last_name = 'Tester' WHERE id = ?",
        id);
  }

  private Map<String, Object> details(long id) {
    return jdbcTemplate.queryForMap(
        "SELECT email, phone_number, credentials, district, changed_first_name, changed_last_name"
            + " FROM station WHERE id = ?",
        id);
  }

  private Long replacementOf(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT replaced_by_station_id FROM station WHERE id = ?", Long.class, id);
  }

  private boolean isDeactivated(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT is_deactivated FROM station WHERE id = ?", Boolean.class, id);
  }
}
