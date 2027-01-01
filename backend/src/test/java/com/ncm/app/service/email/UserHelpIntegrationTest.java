package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * What an Admin does to help a User (spec A2.7 AC5 to AC8). In this package because {@link
 * Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class UserHelpIntegrationTest extends IntegrationTest {

  private static final String PASSWORD = "password-for-tests";
  private static final String NEW_PASSWORD = "another-password-for-tests";
  private static final String IDENTITY_CHECKED = "{\"isIdentityChecked\": true}";
  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final String email = UUID.randomUUID() + "@example.com";
  private final String newEmail = "new-" + email;

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestAdmins testAdmins;
  private final TestUsers testUsers;
  private final TestStations testStations;
  private final TestEmailKeys testEmailKeys;
  private final TestAdminActions testAdminActions;
  private final UserAccountService userAccountService;
  private final TotpService totpService;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName admin;
  private AccountName user;
  private Cookie cookie;

  @Autowired
  UserHelpIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestAdmins testAdmins,
      TestUsers testUsers,
      TestStations testStations,
      TestEmailKeys testEmailKeys,
      TestAdminActions testAdminActions,
      UserAccountService userAccountService,
      TotpService totpService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testAdmins = testAdmins;
    this.testUsers = testUsers;
    this.testStations = testStations;
    this.testEmailKeys = testEmailKeys;
    this.testAdminActions = testAdminActions;
    this.userAccountService = userAccountService;
    this.totpService = totpService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addAnAdminAndAUserAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    admin = testAdmins.add("admin-" + email, PASSWORD);
    cookie = testLogin.signInWithCode(admin);
    user = testUsers.add(email, PASSWORD);
  }

  @AfterEach
  void deleteStations() {
    testStations.deleteAll();
  }

  @Test
  void AC5_theResetLinkGoesOnlyToTheUser(CapturedOutput log) throws Exception {
    askAsAdmin("password-reset-link", "")
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));

    OutgoingEmail sent = sentEmails(1).getFirst();
    assertThat(sent.details().to()).containsExactly(email);
    String token = tokenIn(sent.body().textBody());
    assertThat(log.getAll()).doesNotContain(token).doesNotContain(email);
    mockMvc
        .perform(
            json(
                post("/api/v1/password-reset/complete"),
                "{\"token\": \"%s\", \"password\": \"%s\"}".formatted(token, NEW_PASSWORD)))
        .andExpect(status().isOk());
    logIn(email, NEW_PASSWORD).andExpect(status().isNoContent());
    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_PASSWORD_RESET_REQUESTED"));
  }

  @Test
  void AC5_anAdminIsToldWhenTheAddressGotTooManyLinks() throws Exception {
    for (int link = 1; link <= 3; link++) {
      askAsAdmin("password-reset-link", "").andExpect(status().isAccepted());
    }

    askAsAdmin("password-reset-link", "").andExpect(jsonPath("$.code").value("TOO_MANY_EMAILS"));

    assertThat(testAdminActions.on(user.id())).hasSize(3);
  }

  @Test
  void AC6_theOldAddressIsToldAndTheNewOneConfirmsWhileTheUserIsLoggedIn() throws Exception {
    askAsAdmin("email-change", "{\"newEmail\": \"%s\"}".formatted(newEmail))
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));

    List<OutgoingEmail> emails = sentEmails(2);
    assertThat(emails.get(0).details().to()).containsExactly(email);
    assertThat(emails.get(1).details().to()).containsExactly(newEmail);
    logIn(email, PASSWORD).andExpect(status().isNoContent());
    String token = "{\"token\": \"%s\"}".formatted(tokenIn(emails.get(1).body().textBody()));
    String confirm = "/api/v1/account/email-change/confirm";
    mockMvc.perform(json(post(confirm), token)).andExpect(status().isUnauthorized());
    mockMvc.perform(json(post(confirm), token).cookie(cookie)).andExpect(status().isForbidden());
    mockMvc
        .perform(json(post(confirm), token).cookie(testLogin.signIn(user)))
        .andExpect(status().isNoContent());
    logIn(newEmail, PASSWORD).andExpect(status().isNoContent());
    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_EMAIL_CHANGE_REQUESTED"));
  }

  @Test
  void AC6_anAddressWithAnAccountIsRefusedAndNobodyIsTold() throws Exception {
    testUsers.delete(testUsers.add(newEmail, PASSWORD));

    askAsAdmin("email-change", "{\"newEmail\": \"%s\"}".formatted(newEmail))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("EMAIL_IN_USE"));

    assertNothingHappened();
  }

  @Test
  void AC6_withoutTheNoticeToTheOldAddressThereIsNoLink() throws Exception {
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("HTTP 500"));

    askAsAdmin("email-change", "{\"newEmail\": \"%s\"}".formatted(newEmail))
        .andExpect(status().isBadGateway());

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM one_use_link WHERE holder = ?",
                Integer.class,
                user.toString()))
        .isZero();
    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  @Test
  void AC7_removingTheAppEndsTheSessionsAndTellsTheUser() throws Exception {
    turnOnApp();
    Cookie userCookie = testLogin.signInWithCode(user);

    askAsAdmin("authenticator-app/remove", IDENTITY_CHECKED).andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/v1/session").cookie(userCookie))
        .andExpect(jsonPath("$.visitor").value("GUEST"));
    OutgoingEmail notice = sentEmails(1).getFirst();
    assertThat(notice.details().to()).containsExactly(email);
    assertThat(notice.body().textBody()).contains("removed the authenticator app");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM recovery_code WHERE account_name = ?",
                Integer.class,
                user.toString()))
        .isZero();
    mockMvc.perform(get("/api/v1/account").cookie(logInCookie())).andExpect(status().isOk());
    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_AUTHENTICATOR_APP_REMOVED"));
  }

  /** After a password reset, only the app or a recovery code counts, and both are gone now. */
  @Test
  void AC7_emailCodesStayOnAndWorkAgainAfterAPasswordReset() throws Exception {
    turnOnApp();
    userAccountService.turnOnEmailCodes(user);
    jdbcTemplate.update("UPDATE user_account SET must_use_app = true WHERE id = ?", user.id());

    askAsAdmin("authenticator-app/remove", IDENTITY_CHECKED).andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/v1/session").cookie(logInCookie()))
        .andExpect(jsonPath("$.owedStep").value("SECOND_FACTOR"))
        .andExpect(jsonPath("$.secondStepMethods").value(hasItem("EMAIL")))
        .andExpect(jsonPath("$.secondStepMethods").value(not(hasItem("TOTP"))));
    // Also not when the User sets up an app again.
    turnOnApp();
    mockMvc
        .perform(get("/api/v1/session").cookie(logInCookie()))
        .andExpect(jsonPath("$.secondStepMethods").value(hasItem("EMAIL")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"isIdentityChecked\": false}"})
  void AC7_theAdminMustConfirmThatTheyCheckedWhoTheUserIs(String json) throws Exception {
    turnOnApp();

    askAsAdmin("authenticator-app/remove", json).andExpect(status().isBadRequest());

    assertThat(totpService.isOn(user)).isTrue();
    assertNothingHappened();
  }

  @Test
  void AC7_withoutAnAppThereIsNothingToRemove() throws Exception {
    askAsAdmin("authenticator-app/remove", IDENTITY_CHECKED)
        .andExpect(jsonPath("$.code").value("AUTHENTICATOR_APP_MISSING"));

    assertNothingHappened();
  }

  @Test
  void AC8_releasingAStationErasesItsDetailsAndTellsTheUser() throws Exception {
    String callsign = "W" + email.substring(0, 8).toUpperCase();
    long station = testStations.add(callsign);
    testStations.claim(user, station);
    jdbcTemplate.update("UPDATE station SET phone_number = '1' WHERE id = ?", station);

    release(station).andExpect(status().isNoContent());

    assertThat(userAccountService.getAccount(user)).isNotNull();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM user_account WHERE id = ? AND ham_station_id IS NULL",
                Integer.class,
                user.id()))
        .isEqualTo(1);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT phone_number FROM station WHERE id = ?", String.class, station))
        .isNull();
    OutgoingEmail notice = sentEmails(1).getFirst();
    assertThat(notice.details().to()).containsExactly(email);
    assertThat(notice.body().textBody()).contains(callsign);
    assertThat(testAdminActions.on(user.id())).containsExactly(by(admin, "USER_STATION_RELEASED"));
    mockMvc
        .perform(
            json(post("/api/v1/admin/admin-actions/search"), "{\"text\": \"%s\"}".formatted(email))
                .cookie(cookie))
        .andExpect(jsonPath("$.content[0].detail").value("Station " + station));
  }

  @Test
  void AC8_onlyAStationOfThisUserIsReleased() throws Exception {
    long station = testStations.add("K" + email.substring(0, 8).toUpperCase());
    testStations.claim(testUsers.add("other-" + email, PASSWORD), station);

    release(station).andExpect(status().isNotFound());

    assertNothingHappened();
  }

  @ParameterizedTest
  @ValueSource(strings = {"password-reset-link", "email-change", "authenticator-app/remove"})
  void AC5_AC6_AC7_aSuspendedUserIsRefused(String action) throws Exception {
    testUsers.suspend(user);

    askAsAdmin(action, bodyFor(action))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("USER_NOT_ACTIVE"));

    assertNothingHappened();
  }

  @ParameterizedTest
  @ValueSource(strings = {"password-reset-link", "email-change", "authenticator-app/remove"})
  void AC3_everyChangeNeedsAnAdminWithARecentCode(String action) throws Exception {
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));

    ask(action, bodyFor(action), testLogin.signIn(user)).andExpect(status().isForbidden());
    ask(action, bodyFor(action), oldCode)
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));
    mockMvc
        .perform(delete(userPath("stations/1")).cookie(oldCode).with(csrfToken()))
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));

    assertNothingHappened();
  }

  private String bodyFor(String action) {
    return switch (action) {
      case "email-change" -> "{\"newEmail\": \"%s\"}".formatted(newEmail);
      case "authenticator-app/remove" -> IDENTITY_CHECKED;
      default -> "";
    };
  }

  private void assertNothingHappened() {
    assertThat(testAdminActions.on(user.id())).isEmpty();
    verify(smtp2GoClient, after(200).never()).send(any(), any());
  }

  private void turnOnApp() {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    totpService.confirmSetup(user, app.code());
  }

  private ResultActions askAsAdmin(String action, String json) throws Exception {
    return ask(action, json, cookie);
  }

  private ResultActions ask(String action, String json, Cookie sessionCookie) throws Exception {
    return mockMvc.perform(json(post(userPath(action)), json).cookie(sessionCookie));
  }

  private ResultActions release(long stationId) throws Exception {
    return mockMvc.perform(
        delete(userPath("stations/" + stationId)).cookie(cookie).with(csrfToken()));
  }

  private String userPath(String action) {
    return "/api/v1/admin/users/" + user.id() + "/" + action;
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String json) {
    return request.contentType(MediaType.APPLICATION_JSON).content(json).with(csrfToken());
  }

  private ResultActions logIn(String address, String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login")
            .param("email", address)
            .param("password", password)
            .with(csrfToken()));
  }

  private Cookie logInCookie() throws Exception {
    return logIn(email, PASSWORD).andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }

  private List<OutgoingEmail> sentEmails(int count) {
    ArgumentCaptor<OutgoingEmail> emails = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS).times(count)).send(any(), emails.capture());
    return emails.getAllValues();
  }
}
