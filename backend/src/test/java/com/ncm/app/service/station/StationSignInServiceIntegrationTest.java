package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestLicenses.amateur;
import static com.ncm.TestLicenses.gmrs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(OutputCaptureExtension.class)
class StationSignInServiceIntegrationTest extends IntegrationTest {

  private static final String LICENSED = "sign-in";
  private static final String TEMPORARY = "temporary-sign-in";

  private final MockMvc mockMvc;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  @Autowired
  StationSignInServiceIntegrationTest(
      MockMvc mockMvc,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestUsers testUsers,
      TestLogin testLogin,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void addLicense() throws Exception {
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testLicenses.save(amateur(5, "W1TST"));
  }

  @AfterEach
  void deleteEverything() {
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
  }

  @Test
  void AC14_anFccCallsignSignsInAndCreatesTheStationOnce() throws Exception {
    Cookie phone = signedIn(" w1tst ");
    Cookie laptop = signedIn("W1TST");

    assertSession("STATION", "W1TST", phone);
    assertSession("STATION", "W1TST", laptop);
    assertThat(countStations()).isEqualTo(1);
  }

  @Test
  void AC14_aClaimedStationIsRefusedWithARequestToLogIn() throws Exception {
    testLicenses.save(gmrs(6, "WRAA001"));
    AccountName user = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
    signedIn("W1TST");
    signedIn("WRAA001");
    testStations.signEveryoneOut();
    testStations.claim(user, 5);
    testStations.claim(user, 6);

    for (String callsign : new String[] {"W1TST", "WRAA001"}) {
      signIn(LICENSED, callsign)
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.code").value("STATION_CLAIMED"))
          .andExpect(jsonPath("$.detail").value(containsString("Log in")));
    }
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  /** The claim locks the Station first. */
  @Test
  void AC14_aSignInAtTheSameMomentAsAClaimWaitsAndIsRefused() throws Exception {
    signedIn("W1TST");
    testStations.signEveryoneOut();
    AccountName user = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");

    CompletableFuture<ResultActions> signIn =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.queryForList("SELECT id FROM station WHERE id = 5 FOR UPDATE");
          CompletableFuture<ResultActions> request =
              CompletableFuture.supplyAsync(() -> signInUnchecked("W1TST"));
          awaitAWaitingLock();
          testStations.claim(user, 5);
          return request;
        });

    signIn.get(10, TimeUnit.SECONDS).andExpect(jsonPath("$.code").value("STATION_CLAIMED"));
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "EMCOMM, INVALID_CALLSIGN",
    "W1NONE, INVALID_CALLSIGN",
    "W1XYZ, NO_ACTIVE_LICENSE",
    "W1BAD, LICENSE_DAMAGED"
  })
  void AC14_otherRefusalsKeepTheirCodes(String callsign, String code) throws Exception {
    testLicenses.save(
        new License(
            LicenseType.AMATEUR, 7, "W1BAD", null, null, null, null, null, null, null, true));

    signIn(LICENSED, callsign)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value(code));

    assertThat(countStations()).isZero();
  }

  @Test
  void AC15_aMissingLocationNeverPreventsSigningIn() throws Exception {
    GeocodingStandIn.reset();

    assertSession("STATION", "W1TST", signedIn("W1TST"));
  }

  @Test
  void AC16_after1000NewStationsIn24HoursAddressesAreNotLookedUp() throws Exception {
    addStations(1000, "23 hours");
    int before = GeocodingStandIn.requestedPaths().size();

    assertSession("STATION", "W1TST", signedIn("W1TST"));

    assertThat(GeocodingStandIn.requestedPaths()).hasSize(before);
    assertThat(isNoticeDue()).as("Admins are told that it has no location").isTrue();
  }

  @Test
  void AC16_olderStationsDoNotCountAndTheLimitIsNotReachedBefore() throws Exception {
    addStations(999, "23 hours");
    addStations(5, "25 hours");
    int before = GeocodingStandIn.requestedPaths().size();

    signedIn("W1TST");

    assertThat(GeocodingStandIn.requestedPaths().size()).isGreaterThan(before);
    assertThat(isNoticeDue()).isFalse();
  }

  @Test
  void AC18_aNonHamCallsignSignsInAsATemporaryStation() throws Exception {
    ResultActions answer = signIn(TEMPORARY, "emcomm").andExpect(status().isNoContent());

    assertSession("STATION", "EMCOMM", stationCookieOf(answer));
    signIn(TEMPORARY, "EMCOMM")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CALLSIGN_IN_USE"));
    signIn(TEMPORARY, "W1-AW")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("CALLSIGN_NOT_ALLOWED"));
  }

  @ParameterizedTest
  @CsvSource({"sign-in, W1TST, USER", "temporary-sign-in, EMCOMM, ADMIN"})
  void AC12_signingInWithACallsignWhileLoggedInIsRefused(
      String path, String callsign, AccountKind kind) throws Exception {
    Cookie login = testLogin.signIn(new AccountName(kind, UUID.randomUUID()));

    signIn(path, callsign, login)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ALREADY_LOGGED_IN"));

    assertThat(countStations()).isZero();
  }

  @ParameterizedTest
  @ValueSource(strings = {LICENSED, TEMPORARY})
  void signingInNeedsACsrfToken(String path) throws Exception {
    mockMvc.perform(request(path, "W1TST")).andExpect(status().isForbidden());

    assertThat(countStations()).isZero();
  }

  @Test
  void theCallsignIsNeverLogged(CapturedOutput log) throws Exception {
    signIn(LICENSED, "W1TST");
    signIn(LICENSED, "W1XYZ");
    signIn(TEMPORARY, "EMCOMM");
    signIn(TEMPORARY, "EMCOMM");

    assertThat(log.getAll()).doesNotContainIgnoringCase("W1TST", "W1XYZ", "EMCOMM");
  }

  private Cookie signedIn(String callsign) throws Exception {
    return stationCookieOf(signIn(LICENSED, callsign).andExpect(status().isNoContent()));
  }

  private ResultActions signIn(String path, String callsign, Cookie... cookies) throws Exception {
    MockHttpServletRequestBuilder request = request(path, callsign).with(csrfToken());
    return mockMvc.perform(cookies.length == 0 ? request : request.cookie(cookies));
  }

  private ResultActions signInUnchecked(String callsign) {
    try {
      return signIn(LICENSED, callsign);
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static MockHttpServletRequestBuilder request(String path, String callsign) {
    return post("/api/v1/station/" + path)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"callsign\": \"" + callsign + "\"}");
  }

  private static Cookie stationCookieOf(ResultActions answer) {
    return answer.andReturn().getResponse().getCookie(TestStations.STATION_COOKIE);
  }

  private void assertSession(String visitor, String callsign, Cookie station) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(station))
        .andExpect(jsonPath("$.visitor").value(visitor))
        .andExpect(jsonPath("$.stationCallsign").value(callsign));
  }

  private void addStations(int stations, String age) {
    jdbcTemplate.update(
        """
        INSERT INTO station
          (id, callsign, license_type, country, date_created, license_hash, address_hash, version)
        SELECT hashtext(? || number)::bigint + 10000000000, ? || number, 'AMATEUR', 'US',
          now() - CAST(? AS interval), '', '', 0
        FROM generate_series(1, ?) number
        """,
        age,
        age,
        age,
        stations);
  }

  private int countStations() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM station", Integer.class);
  }

  private boolean isNoticeDue() {
    return jdbcTemplate.queryForObject(
        "SELECT is_location_notice_due FROM station WHERE id = 5", Boolean.class);
  }

  private void awaitAWaitingLock() {
    await()
        .until(() ->
            jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock'",
                    Integer.class)
                > 0);
  }
}
