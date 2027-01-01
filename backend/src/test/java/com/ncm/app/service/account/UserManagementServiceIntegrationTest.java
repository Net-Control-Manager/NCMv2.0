package com.ncm.app.service.account;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.login.EmailCodeService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@ExtendWith(OutputCaptureExtension.class)
class UserManagementServiceIntegrationTest extends IntegrationTest {

  private static final String USERS = "/api/v1/admin/users/";
  private static final String PASSWORD = "user-password-for-tests";

  /** In every address of one test, and in no other one. */
  private final String marker = UUID.randomUUID().toString();

  private final String email = "a-" + marker + "@example.com";

  private final MockMvc mockMvc;
  private final OneUseLinkService oneUseLinkService;
  private final UserAccountService userAccountService;
  private final EmailCodeService emailCodeService;
  private final TotpService totpService;
  private final TestAdmins testAdmins;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final TestStations testStations;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;

  private AccountName admin;
  private AccountName user;
  private Cookie cookie;

  @Autowired
  UserManagementServiceIntegrationTest(
      MockMvc mockMvc,
      OneUseLinkService oneUseLinkService,
      UserAccountService userAccountService,
      EmailCodeService emailCodeService,
      TotpService totpService,
      TestAdmins testAdmins,
      TestUsers testUsers,
      TestLogin testLogin,
      TestStations testStations,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.oneUseLinkService = oneUseLinkService;
    this.userAccountService = userAccountService;
    this.emailCodeService = emailCodeService;
    this.totpService = totpService;
    this.testAdmins = testAdmins;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.testStations = testStations;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addAnAdminAndAUser() throws Exception {
    admin = testAdmins.add("admin-" + marker + "@example.com", PASSWORD);
    cookie = testLogin.signInWithCode(admin);
    user = testUsers.add(email, PASSWORD);
  }

  @AfterEach
  void deleteStations() {
    testStations.deleteAll();
  }

  @Test
  void AC7_anAdminFindsUsersByPartOfTheAddress() throws Exception {
    testUsers.suspend(testUsers.add("b-" + marker + "@example.com", PASSWORD));
    testUsers.delete(testUsers.add("c-" + marker + "@example.com", PASSWORD));

    search(marker.toUpperCase(), "")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(3))
        .andExpect(jsonPath("$.content[0].email").value(email))
        .andExpect(jsonPath("$.content[0].id").value(user.id().toString()))
        .andExpect(jsonPath("$.content[0].isSuspended").value(false))
        .andExpect(jsonPath("$.content[1].isSuspended").value(true))
        .andExpect(jsonPath("$.content[2].isDeleted").value(true));
  }

  @Test
  void A27_AC4_anAdminFindsAUserByPartOfACallsign() throws Exception {
    String callsign = "W" + marker.substring(0, 8).toUpperCase();
    testStations.claim(user, testStations.add(callsign));
    testStations.claim(user, testStations.add("G" + callsign, LicenseType.GMRS));
    testUsers.add("b-" + marker + "@example.com", PASSWORD);

    search(callsign.toLowerCase(), "")
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].email").value(email))
        .andExpect(jsonPath("$.content[0].stations[0].callsign").value(callsign))
        .andExpect(jsonPath("$.content[0].stations[1].kind").value("GMRS"));
  }

  @Test
  void A27_AC4_usersAreFilteredByStatus() throws Exception {
    testUsers.suspend(testUsers.add("b-" + marker + "@example.com", PASSWORD));
    testUsers.delete(testUsers.add("c-" + marker + "@example.com", PASSWORD));

    assertOnlyUserWith("ACTIVE", "a-");
    assertOnlyUserWith("SUSPENDED", "b-");
    assertOnlyUserWith("DELETED", "c-");
  }

  @Test
  void A27_AC4_theListShowsWhich2faAUserHas() throws Exception {
    search(marker, "")
        .andExpect(jsonPath("$.content[0].hasAuthenticatorApp").value(false))
        .andExpect(jsonPath("$.content[0].usesEmailCodes").value(false));
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    totpService.confirmSetup(user, app.code());
    userAccountService.turnOnEmailCodes(user);

    search(marker, "")
        .andExpect(jsonPath("$.content[0].hasAuthenticatorApp").value(true))
        .andExpect(jsonPath("$.content[0].usesEmailCodes").value(true));
  }

  @Test
  void AC7_usersComeInSortedPages() throws Exception {
    testUsers.suspend(testUsers.add("b-" + marker + "@example.com", PASSWORD));

    search(marker, "?page=1&size=1")
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].email").value("b-" + marker + "@example.com"))
        .andExpect(jsonPath("$.page.totalPages").value(2));
    search(marker, "?sort=isSuspended,desc")
        .andExpect(jsonPath("$.content[0].isSuspended").value(true));
    search("", "?size=5000").andExpect(jsonPath("$.page.size").value(100));
  }

  /** The order of the password hashes would say something about them. */
  @ParameterizedTest
  @ValueSource(strings = {"passwordHash", "unknown"})
  void AC7_usersCanNotBeSortedByOtherFields(String field) throws Exception {
    search(marker, "?sort=" + field)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SORT_UNKNOWN"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"%", "_"})
  void AC7_aSearchHasNoWildcards(String text) throws Exception {
    search(text + marker, "").andExpect(jsonPath("$.page.totalElements").value(0));
  }

  @Test
  void AC7_suspendingEndsTheSessionsAndCancelsLinksAndCodes() throws Exception {
    Cookie userCookie = testLogin.signIn(user);
    oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, user.toString());
    oneUseLinkService.createEmailChangeLink(user.toString(), "new-" + email);
    emailCodeService.createCode(user);

    change("suspend").andExpect(status().isOk()).andExpect(jsonPath("$.isSuspended").value(true));

    assertVisitor(userCookie, "GUEST");
    logIn().andExpect(status().isUnauthorized());
    assertThat(count("SELECT count(*) FROM one_use_link WHERE holder = ?")).isZero();
    assertThat(count("SELECT count(*) FROM email_code WHERE account_name = ?")).isZero();
  }

  /** A login at the moment of the suspension could leave a session behind. */
  @Test
  void AC7_aSessionThatOutlivesTheSuspensionOpensNothing() throws Exception {
    TestLogin.callAs(admin, () -> userAccountService.suspendUser(user));
    Cookie left = testLogin.signIn(user);

    mockMvc.perform(get("/api/v1/account").cookie(left)).andExpect(status().isForbidden());

    change("unsuspend");
    mockMvc.perform(get("/api/v1/account").cookie(left)).andExpect(status().isOk());
  }

  @Test
  void AC7_anUnsuspendedUserCanLogInAgain() throws Exception {
    change("suspend");

    change("unsuspend")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isSuspended").value(false));

    logIn().andExpect(status().isNoContent());
  }

  @Test
  void AC7_aRestoredUserLogsInWithTheSame2faAsBefore() throws Exception {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    totpService.confirmSetup(user, app.code());
    userAccountService.turnOnEmailCodes(user);
    userAccountService.deleteUser(user);
    logIn().andExpect(status().isUnauthorized());

    change("restore").andExpect(status().isOk()).andExpect(jsonPath("$.isDeleted").value(false));

    Cookie userCookie = logIn().andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
    mockMvc
        .perform(get("/api/v1/session").cookie(userCookie))
        .andExpect(jsonPath("$.owedStep").value("SECOND_FACTOR"))
        .andExpect(jsonPath("$.secondStepMethods.length()").value(3));
    assertThat(totpService.useCode(user, app.nextCode())).isTrue();
  }

  @Test
  void AC7_restoringDoesNotEndASuspension() throws Exception {
    change("suspend");
    userAccountService.deleteUser(user);

    change("restore").andExpect(jsonPath("$.isSuspended").value(true));

    logIn().andExpect(status().isUnauthorized());
  }

  @ParameterizedTest
  @ValueSource(strings = {"suspend", "unsuspend", "restore"})
  void AC7_AC17_changesNeedAnAdminWithARecentCode(String action) throws Exception {
    String path = USERS + user.id() + "/" + action;

    send(path, "").andExpect(status().isUnauthorized());
    send(path, "", testLogin.signIn(user)).andExpect(status().isForbidden());
    send(path, "", testLogin.signInWithOldCode(admin, Duration.ofMinutes(11)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));
    send(USERS + UUID.randomUUID() + "/" + action, "", cookie).andExpect(status().isNotFound());
  }

  @Test
  void AC26_everyChangeIsRecordedWithTheAdminWhoDidIt() throws Exception {
    AccountName otherAdmin = testAdmins.add("other-admin-" + marker + "@example.com", PASSWORD);

    change("suspend").andExpect(status().isOk());
    send(USERS + user.id() + "/unsuspend", "", testLogin.signInWithCode(otherAdmin))
        .andExpect(status().isOk());
    change("restore").andExpect(status().isOk());

    assertThat(testAdminActions.on(user.id()))
        .containsExactly(
            by(admin, "USER_SUSPENDED"),
            by(otherAdmin, "USER_UNSUSPENDED"),
            by(admin, "USER_RESTORED"));
  }

  @Test
  void AC26_aRefusedChangeLeavesNoRecord() throws Exception {
    UUID unknown = UUID.randomUUID();
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));

    send(USERS + unknown + "/suspend", "", cookie).andExpect(status().isNotFound());
    send(USERS + user.id() + "/suspend", "", oldCode).andExpect(status().isForbidden());

    assertThat(testAdminActions.on(unknown)).isEmpty();
    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  /** The record fails here because nobody is logged in to name. */
  @Test
  void AC26_withoutARecordNothingChanges() throws Exception {
    oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, user.toString());

    assertThatIllegalStateException().isThrownBy(() -> userAccountService.suspendUser(user));

    logIn().andExpect(status().isNoContent());
    assertThat(count("SELECT count(*) FROM one_use_link WHERE holder = ?")).isEqualTo(1);
  }

  @Test
  void AC7_onlyAdminsCanSearchAndNeedNoRecentCode() throws Exception {
    String json = "{\"text\": \"\"}";

    send(USERS + "search", json).andExpect(status().isUnauthorized());
    send(USERS + "search", json, testLogin.signIn(user)).andExpect(status().isForbidden());
    send(USERS + "search", json, testLogin.signInWithOldCode(admin, Duration.ofHours(2)))
        .andExpect(status().isOk());
  }

  @Test
  void noPersonalDataIsLogged(CapturedOutput log) throws Exception {
    search(email, "");
    change("suspend");

    assertThat(log.getAll()).doesNotContain(marker);
  }

  private ResultActions search(String text, String query) throws Exception {
    return send(USERS + "search" + query, "{\"text\": \"%s\"}".formatted(text), cookie);
  }

  private void assertOnlyUserWith(String status, String startOfEmail) throws Exception {
    String json = "{\"text\": \"%s\", \"status\": \"%s\"}".formatted(marker, status);
    send(USERS + "search", json, cookie)
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].email").value(startsWith(startOfEmail)));
  }

  private ResultActions change(String action) throws Exception {
    return send(USERS + user.id() + "/" + action, "", cookie);
  }

  private ResultActions send(String path, String json, Cookie... cookies) throws Exception {
    MockHttpServletRequestBuilder request =
        post(path).contentType(MediaType.APPLICATION_JSON).content(json).with(csrfToken());
    return mockMvc.perform(cookies.length == 0 ? request : request.cookie(cookies));
  }

  private ResultActions logIn() throws Exception {
    return mockMvc.perform(
        post("/api/v1/login").param("email", email).param("password", PASSWORD).with(csrfToken()));
  }

  private void assertVisitor(Cookie sessionCookie, String visitor) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(sessionCookie))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }

  private long count(String sql) {
    return jdbcTemplate.queryForObject(sql, Long.class, user.toString());
  }
}
