package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Which Station a request acts as, seen through the session answer. */
class CurrentStationServiceIntegrationTest extends IntegrationTest {

  private static final String PASSWORD = "password-for-tests";

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestStations testStations;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TotpService totpService;
  private final JdbcTemplate jdbcTemplate;

  private AccountName user;

  @Autowired
  CurrentStationServiceIntegrationTest(
      MockMvc mockMvc,
      TestStations testStations,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TotpService totpService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testStations = testStations;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.totpService = totpService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addUser() {
    user = testUsers.add(email, PASSWORD);
  }

  @AfterEach
  void deleteStations() {
    testStations.deleteAll();
  }

  @Test
  void AC9_aGuestHasNoStation() throws Exception {
    assertSession("GUEST", null);
  }

  @Test
  void AC9_aCallsignSignInActsAsItsStation() throws Exception {
    assertSession("STATION", "W1TST", testStations.signIn("W1TST"));
    assertSession("STATION", "EMCOMM", testStations.signInTemporarily("EMCOMM"));
  }

  @Test
  void AC9_aUserActsAsTheirHamStationElseTheirGmrsStation() throws Exception {
    Cookie login = testLogin.signIn(user);
    assertSession("USER", null, login);

    testStations.claim(user, testStations.add("WRAA001", LicenseType.GMRS));
    assertSession("USER", "WRAA001", login);

    testStations.claim(user, testStations.add("W1TST"));
    assertSession("USER", "W1TST", login);
  }

  /** Also with a cookie that somehow survived the login. */
  @Test
  void AC9_aLoggedInVisitorNeverActsAsTheStationOfTheCookie() throws Exception {
    AccountName admin = testAdmins.addWithCompletedSetup("admin-" + email, PASSWORD);
    Cookie station = testStations.signIn("W1TST");

    assertSession("USER", null, testLogin.signIn(user), station);
    assertSession("ADMIN", null, testLogin.signInWithCode(admin), station);
  }

  @Test
  void AC9_aUserWhoStillOwesTheCodeHasNoStation() throws Exception {
    testStations.claim(user, testStations.add("W1TST"));
    AuthenticatorApp app =
        new AuthenticatorApp(totpService.startSetup(user, "a@example.com").secret());
    totpService.confirmSetup(user, app.code());

    assertSession("USER", null, testLogin.signIn(user));
    assertSession("USER", "W1TST", testLogin.signInWithCode(user));
  }

  @Test
  void AC9_aSuspendedUserHasNoStation() throws Exception {
    testStations.claim(user, testStations.add("W1TST"));
    Cookie login = testLogin.signIn(user);
    testUsers.suspend(user);

    assertSession("USER", null, login);
  }

  @Test
  void AC11_aReleasedClaimCountsAtTheNextRequest() throws Exception {
    testStations.claim(user, testStations.add("W1TST"));
    Cookie login = testLogin.signIn(user);
    assertSession("USER", "W1TST", login);

    jdbcTemplate.update("UPDATE user_account SET ham_station_id = null");

    assertSession("USER", null, login);
  }

  @Test
  void AC11_aDeactivatedStationCountsAtTheNextRequest() throws Exception {
    Cookie station = testStations.signIn("W1TST");
    testStations.claim(user, testStations.stationId("W1TST"));
    testStations.claim(user, testStations.add("WRAA001", LicenseType.GMRS));
    Cookie login = testLogin.signIn(user);

    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE callsign = 'W1TST'");

    assertSession("USER", "WRAA001", login);
    assertSession("GUEST", null, station);
  }

  @Test
  void AC11_aRevokedSignInCountsAtTheNextRequest() throws Exception {
    Cookie station = testStations.signIn("W1TST");
    assertSession("STATION", "W1TST", station);

    testStations.signEveryoneOut();

    assertSession("GUEST", null, station);
  }

  @Test
  void AC12_loggingInWithThePasswordEndsTheSignInAndTheTemporaryStation() throws Exception {
    Cookie station = testStations.signInTemporarily("EMCOMM");

    logIn(PASSWORD, station).andExpect(status().isNoContent());

    assertSession("GUEST", null, station);
    assertSession("STATION", "EMCOMM", testStations.signInTemporarily("EMCOMM"));
  }

  @Test
  void AC12_aRefusedLoginEndsNothing() throws Exception {
    Cookie station = testStations.signInTemporarily("EMCOMM");

    logIn("wrong-password", station).andExpect(status().isUnauthorized());

    assertSession("STATION", "EMCOMM", station);
  }

  private ResultActions logIn(String password, Cookie station) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login")
            .param("email", email)
            .param("password", password)
            .cookie(station)
            .with(csrfToken()));
  }

  private void assertSession(String visitor, String callsign, Cookie... cookies) throws Exception {
    var request = get("/api/v1/session");
    mockMvc
        .perform(cookies.length == 0 ? request : request.cookie(cookies))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.visitor").value(visitor))
        .andExpect(jsonPath("$.stationCallsign").value(callsign));
  }
}
