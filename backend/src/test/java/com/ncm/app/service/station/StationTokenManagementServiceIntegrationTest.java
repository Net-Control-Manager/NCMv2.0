package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class StationTokenManagementServiceIntegrationTest extends IntegrationTest {

  private static final String TOKENS = "/api/v1/admin/station-tokens/";

  /** In every callsign of one test, and in no other one. */
  private final String marker = UUID.randomUUID().toString().toUpperCase();

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;

  private Cookie cookie;

  @Autowired
  StationTokenManagementServiceIntegrationTest(
      MockMvc mockMvc,
      TestStations testStations,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void logInAnAdmin() throws Exception {
    cookie = testLogin.signInWithCode(admin);
  }

  @AfterEach
  void deleteStations() {
    testStations.deleteAll();
  }

  @Test
  void A25_AC20_revokingTheTokenOfATemporaryStationEndsTheStationToo() throws Exception {
    Cookie station = testStations.signInTemporarily("EMCOMM");

    search(cookie, "COMM", "?sort=callsign")
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].callsign").value("EMCOMM"));
    revoke(cookie, idOf("EMCOMM")).andExpect(status().isNoContent());

    assertVisitor(station, "GUEST");
    assertThat(
            jdbcTemplate.queryForObject("SELECT is_deleted FROM temporary_station", Boolean.class))
        .isTrue();
  }

  @Test
  void AC7_anAdminFindsTokensByPartOfTheCallsignWithoutSeeingTheHash() throws Exception {
    testStations.signIn("B" + marker);
    testStations.signIn("A" + marker);

    search(cookie, marker.toLowerCase(), "?sort=callsign")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(2))
        .andExpect(jsonPath("$.content[0].callsign").value("A" + marker))
        .andExpect(jsonPath("$.content[0].createdAt").isNotEmpty())
        .andExpect(jsonPath("$.content[0].lastUsedAt").isNotEmpty())
        .andExpect(jsonPath("$.content[0].length()").value(4));
    search(cookie, marker, "?sort=callsign&page=1&size=1")
        .andExpect(jsonPath("$.content[0].callsign").value("B" + marker));
  }

  /** The order of the hashes would say something about them. */
  @Test
  void AC7_tokensCanNotBeSortedByTheHash() throws Exception {
    search(cookie, marker, "?sort=tokenHash")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SORT_UNKNOWN"));
  }

  @Test
  void AC7_AC23_aRevokedStationIsAGuestAndTheOthersStay() throws Exception {
    Cookie station = testStations.signIn(marker);
    String id = idOf(marker);
    Cookie otherDevice = testStations.signIn(marker);

    revoke(cookie, id).andExpect(status().isNoContent());

    assertVisitor(station, "GUEST");
    assertVisitor(otherDevice, "STATION");
    revoke(cookie, id).andExpect(status().isNotFound());
  }

  @Test
  void AC26_aRevocationIsRecordedOnceWithTheAdminWhoDidIt() throws Exception {
    testStations.signIn(marker);
    String id = idOf(marker);

    revoke(cookie, id).andExpect(status().isNoContent());
    revoke(cookie, id).andExpect(status().isNotFound());

    assertThat(testAdminActions.on(UUID.fromString(id)))
        .containsExactly(by(admin, "STATION_TOKEN_REVOKED"));
  }

  @Test
  void AC7_revokingNeedsACodeFromTheLast10Minutes() throws Exception {
    Cookie station = testStations.signIn(marker);
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));

    search(oldCode, marker, "").andExpect(status().isOk());
    revoke(oldCode, idOf(marker))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));

    assertVisitor(station, "STATION");
  }

  @Test
  void AC7_revokingNeedsACsrfToken() throws Exception {
    Cookie station = testStations.signIn(marker);

    mockMvc.perform(delete(TOKENS + idOf(marker)).cookie(cookie)).andExpect(status().isForbidden());

    assertVisitor(station, "STATION");
  }

  /** Not even a station with its own token: it can only sign out. */
  @ParameterizedTest
  @ValueSource(strings = {"station", "user", "admin without a code"})
  void AC7_onlyAdminsFindAndRevokeTokens(String visitor) throws Exception {
    Cookie station = testStations.signIn(marker);
    String id = idOf(marker);
    Cookie caller =
        switch (visitor) {
          case "station" -> station;
          case "user" ->
              testLogin.signInWithCode(new AccountName(AccountKind.USER, UUID.randomUUID()));
          default -> testLogin.signIn(admin);
        };
    int refused = visitor.equals("station") ? 401 : 403;

    search(caller, marker, "").andExpect(status().is(refused));
    revoke(caller, id).andExpect(status().is(refused));

    assertVisitor(station, "STATION");
  }

  private ResultActions search(Cookie caller, String text, String query) throws Exception {
    return mockMvc.perform(
        post(TOKENS + "search" + query)
            .cookie(caller)
            .with(csrfToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"callsign\": \"" + text + "\"}"));
  }

  private ResultActions revoke(Cookie caller, String id) throws Exception {
    return mockMvc.perform(delete(TOKENS + id).cookie(caller).with(csrfToken()));
  }

  private String idOf(String callsign) throws Exception {
    String json = search(cookie, callsign, "").andReturn().getResponse().getContentAsString();
    return JsonPath.read(json, "$.content[0].id");
  }

  private void assertVisitor(Cookie station, String visitor) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(station))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }
}
