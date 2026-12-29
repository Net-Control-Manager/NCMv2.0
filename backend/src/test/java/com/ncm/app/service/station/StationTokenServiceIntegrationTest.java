package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.util.Sha256;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@ExtendWith(OutputCaptureExtension.class)
class StationTokenServiceIntegrationTest extends IntegrationTest {

  private static final int DAYS_400 = (int) Duration.ofDays(400).toSeconds();

  /** Not used by any other test. */
  private final String callsign = "T-" + UUID.randomUUID().toString().toUpperCase();

  private final MockMvc mockMvc;
  private final StationTokenService stationTokenService;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  StationTokenServiceIntegrationTest(
      MockMvc mockMvc,
      StationTokenService stationTokenService,
      TestStations testStations,
      TestLogin testLogin,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.stationTokenService = stationTokenService;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.jdbcTemplate = jdbcTemplate;
  }

  @AfterEach
  void deleteStations() {
    testStations.deleteAll();
  }

  @Test
  void AC21_onlyTheHashIsStoredWithTheStationAndTimes() {
    Instant before = Instant.now().minusSeconds(1);
    long stationId = testStations.add(callsign);

    String token = testStations.signIn(callsign).getValue();

    assertThat(token).matches("[0-9a-f]{64}");
    Map<String, Object> row =
        jdbcTemplate.queryForMap("SELECT * FROM station_token WHERE station_id = ?", stationId);
    assertThat(row)
        .containsOnlyKeys(
            "id", "token_hash", "station_id", "temporary_station_id", "created_at", "last_used_at")
        .containsEntry("token_hash", Sha256.hexOf(token))
        .containsEntry("temporary_station_id", null);
    assertThat(row.values().toString()).doesNotContain(token);
    assertThat(timeOf("created_at")).isAfter(before).isEqualTo(timeOf("last_used_at"));
  }

  @Test
  void AC21_everyTokenIsDifferent() {
    assertThat(testStations.signIn(callsign).getValue())
        .isNotEqualTo(testStations.signIn(callsign).getValue());
    assertThat(countTokens()).isEqualTo(2);
  }

  @Test
  void AC21_theTokenIsNeverLogged(CapturedOutput output) throws Exception {
    Cookie station = testStations.signIn(callsign);
    session(station);
    signOut(station);

    assertThat(output.getAll()).doesNotContain(station.getValue());
  }

  @Test
  void AC22_theCookieIdentifiesAStationAndIsRenewedFor400DaysOnEachVisit() throws Exception {
    Cookie station = testStations.signIn(callsign);
    assertProtected(station);
    assertThat(station.getMaxAge()).isEqualTo(DAYS_400);

    for (int visit = 0; visit < 2; visit++) {
      Cookie renewed = stationCookieOf(assertVisitor("STATION", station));

      assertThat(renewed.getValue()).isEqualTo(station.getValue());
      assertThat(renewed.getMaxAge()).isEqualTo(DAYS_400);
      assertProtected(renewed);
    }
  }

  @Test
  void AC22_aTokenUnusedForYearsStillWorksAndTheVisitIsRecorded() throws Exception {
    Cookie station = testStations.signIn(callsign);
    jdbcTemplate.update(
        """
        UPDATE station_token
        SET created_at = created_at - interval '20 years', last_used_at = '2010-01-01'
        WHERE station_id = ?
        """,
        stationId());

    assertVisitor("STATION", station);

    Instant now = Instant.now();
    assertThat(timeOf("last_used_at")).isBetween(now.minusSeconds(60), now.plusSeconds(1));
    assertThat(timeOf("created_at")).isBefore(now.minus(365, ChronoUnit.DAYS));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "unknown", "%00'; é \\", "user:00000000-0000-0000-0000-000000000000"})
  void AC22_aUselessCookieMeansGuestAndIsRemoved(String value) throws Exception {
    assertRemoved(assertVisitor("GUEST", new Cookie(TestStations.STATION_COOKIE, value)));
  }

  @Test
  void AC22_aGuestGetsNoStationCookie() throws Exception {
    ResultActions answer =
        mockMvc
            .perform(get("/api/v1/session"))
            .andExpect(jsonPath("$.visitor").value("GUEST"))
            .andExpect(jsonPath("$.owedStep").value("NONE"));

    assertThat(stationCookieOf(answer)).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/api/v1/account", "/api/v1/admin/external-service-keys"})
  void AC22_aStationOpensNothingThatNeedsAnAccount(String path) throws Exception {
    mockMvc
        .perform(get(path).cookie(testStations.signIn(callsign)))
        .andExpect(status().isUnauthorized());
  }

  @ParameterizedTest
  @EnumSource(AccountKind.class)
  void A25_AC12_loggingInEndsTheStationWhichIsNotBackAfterTheLogout(AccountKind kind)
      throws Exception {
    Cookie station = testStations.signIn(callsign);
    Cookie otherBrowser = testStations.signIn(callsign);
    MockHttpServletResponse answer =
        testLogin.responseToSignIn(new AccountName(kind, UUID.randomUUID()), station);
    Cookie login = answer.getCookie(TestLogin.SESSION_COOKIE);

    assertThat(answer.getCookie(TestStations.STATION_COOKIE).getMaxAge()).isZero();
    mockMvc
        .perform(post("/api/v1/logout").cookie(login, station).with(csrfToken()))
        .andExpect(status().isNoContent());
    assertVisitor("GUEST", login, station);
    assertVisitor("STATION", otherBrowser);
  }

  @Test
  void AC23_signingOutEndsTheTokenOfThisBrowserOnly() throws Exception {
    Cookie station = testStations.signIn(callsign);
    Cookie otherBrowser = testStations.signIn(callsign);

    assertRemoved(signOut(station).andExpect(status().isNoContent()));

    // The old cookie doesn't work either, for example from a copy.
    assertVisitor("GUEST", station);
    assertVisitor("STATION", otherBrowser);
  }

  @Test
  void AC23_signingOutTheStationKeepsTheLogin() throws Exception {
    Cookie station = testStations.signIn(callsign);
    Cookie login = testLogin.signIn(new AccountName(AccountKind.USER, UUID.randomUUID()));

    mockMvc
        .perform(post("/api/v1/station/sign-out").cookie(login, station).with(csrfToken()))
        .andExpect(status().isNoContent());

    assertVisitor("USER", login);
    assertThat(countTokens()).isZero();
  }

  @Test
  void AC23_signingOutNeedsACsrfToken() throws Exception {
    Cookie station = testStations.signIn(callsign);

    mockMvc
        .perform(post("/api/v1/station/sign-out").cookie(station))
        .andExpect(status().isForbidden());

    assertVisitor("STATION", station);
  }

  @Test
  void AC23_aGuestWhoSignsOutGetsNoError() throws Exception {
    mockMvc
        .perform(post("/api/v1/station/sign-out").with(csrfToken()))
        .andExpect(status().isNoContent());
  }

  @Test
  void AC23_aClaimOfTheCallsignEndsAllItsTokens() throws Exception {
    Cookie phone = testStations.signIn(callsign);
    Cookie laptop = testStations.signIn(callsign);
    Cookie otherStation = testStations.signIn(callsign + "X");

    stationTokenService.endAll(stationId());

    assertRemoved(assertVisitor("GUEST", phone));
    assertVisitor("GUEST", laptop);
    assertVisitor("STATION", otherStation);
  }

  @Test
  void AC23_signingInAgainEndsTheEarlierTokenOfThisBrowser() throws Exception {
    Cookie first = testStations.signIn(callsign);

    Cookie second = testStations.signIn(callsign + "X", first);

    assertVisitor("GUEST", first);
    assertVisitor("STATION", second);
  }

  private ResultActions assertVisitor(String visitor, Cookie... cookies) throws Exception {
    return session(cookies)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.visitor").value(visitor))
        .andExpect(jsonPath("$.owedStep").value("ADMIN".equals(visitor) ? "ADMIN_SETUP" : "NONE"));
  }

  private ResultActions session(Cookie... cookies) throws Exception {
    return mockMvc.perform(get("/api/v1/session").cookie(cookies));
  }

  private ResultActions signOut(Cookie station) throws Exception {
    return mockMvc.perform(post("/api/v1/station/sign-out").cookie(station).with(csrfToken()));
  }

  private static Cookie stationCookieOf(ResultActions answer) {
    return answer.andReturn().getResponse().getCookie(TestStations.STATION_COOKIE);
  }

  private static void assertProtected(Cookie cookie) {
    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(cookie.getSecure()).isTrue();
    assertThat(cookie.getPath()).isEqualTo("/");
    assertThat(cookie.getDomain()).isNull();
    assertThat(cookie.getAttribute("SameSite")).isEqualTo("Strict");
  }

  private static void assertRemoved(ResultActions answer) {
    assertThat(answer.andReturn().getResponse().getHeaders(HttpHeaders.SET_COOKIE))
        .anySatisfy(header ->
            assertThat(header)
                .startsWith(TestStations.STATION_COOKIE + "=;")
                .contains("Max-Age=0", "Path=/", "Secure"));
  }

  private int countTokens() {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM station_token WHERE station_id = ?", Integer.class, stationId());
  }

  private long stationId() {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM station WHERE callsign = ?", Long.class, callsign);
  }

  private Instant timeOf(String column) {
    return jdbcTemplate
        .queryForObject(
            "SELECT " + column + " FROM station_token WHERE station_id = ?",
            Timestamp.class,
            stationId())
        .toInstant();
  }
}
