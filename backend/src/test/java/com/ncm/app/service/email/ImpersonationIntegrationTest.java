package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static com.ncm.TestLicenses.amateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.AccessRules;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.ReflectionUtils;

/**
 * An Admin who acts as a User (spec A2.7 AC9 to AC13). In this package because {@link
 * Smtp2GoClient}, which no test may really call, is only seen here.
 */
class ImpersonationIntegrationTest extends IntegrationTest {

  private static final String PASSWORD = "password-for-tests";
  private static final String ACCOUNT = "/api/v1/account";
  private static final String PHONE_NUMBER = ACCOUNT + "/phone-number";
  private static final String STOP = "/api/v1/impersonation/stop";
  private static final String NEW_PHONE_NUMBER = "{\"phoneNumber\": \"+1 402-555-0100\"}";
  private static final Duration NOW = Duration.ZERO;

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestAdmins testAdmins;
  private final TestUsers testUsers;
  private final TestStations testStations;
  private final TestLicenses testLicenses;
  private final TestGeocoding testGeocoding;
  private final TestEmailKeys testEmailKeys;
  private final TestAdminActions testAdminActions;
  private final UserAccountService userAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final TotpService totpService;
  private final AccountSessions accountSessions;
  private final AccessRules accessRules;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName admin;
  private AccountName user;

  @Autowired
  ImpersonationIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestAdmins testAdmins,
      TestUsers testUsers,
      TestStations testStations,
      TestLicenses testLicenses,
      TestGeocoding testGeocoding,
      TestEmailKeys testEmailKeys,
      TestAdminActions testAdminActions,
      UserAccountService userAccountService,
      OneUseLinkService oneUseLinkService,
      TotpService totpService,
      AccountSessions accountSessions,
      AccessRules accessRules,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testAdmins = testAdmins;
    this.testUsers = testUsers;
    this.testStations = testStations;
    this.testLicenses = testLicenses;
    this.testGeocoding = testGeocoding;
    this.testEmailKeys = testEmailKeys;
    this.testAdminActions = testAdminActions;
    this.userAccountService = userAccountService;
    this.oneUseLinkService = oneUseLinkService;
    this.totpService = totpService;
    this.accountSessions = accountSessions;
    this.accessRules = accessRules;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addAnAdminAndAUserAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    admin = testAdmins.add("admin-" + email, PASSWORD);
    user = testUsers.add(email, PASSWORD);
  }

  @AfterEach
  void deleteStations() {
    testGeocoding.reset();
    testStations.deleteAll();
  }

  @Test
  void AC9_AC10_anAdminActsAsAUserWhoIsToldByEmail() throws Exception {
    // With 2FA, which the Admin doesn't have to pass.
    userAccountService.turnOnEmailCodes(user);
    Cookie adminCookie = testLogin.signInWithCode(admin);

    Cookie cookie = newCookie(start(adminCookie).andExpect(status().isNoContent()));

    session(cookie)
        .andExpect(jsonPath("$.visitor").value("USER"))
        .andExpect(jsonPath("$.owedStep").value("NONE"))
        .andExpect(jsonPath("$.impersonation.userEmail").value(email))
        .andExpect(jsonPath("$.impersonation.secondsLeft").isNumber());
    mockMvc
        .perform(get(ACCOUNT).cookie(cookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email));
    session(adminCookie).andExpect(jsonPath("$.visitor").value("GUEST"));
    ArgumentCaptor<OutgoingEmail> notice = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient).send(any(), notice.capture());
    assertThat(notice.getValue().details().to()).containsExactly(email);
    assertThat(notice.getValue().body().textBody()).contains("using Net Control Manager as you");
    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_IMPERSONATION_STARTED"));
  }

  @Test
  void AC9_withoutARecentCodeOrTheEmailNothingStarts() throws Exception {
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));
    start(oldCode).andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));
    verifyNoInteractions(smtp2GoClient);
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("HTTP 500"));
    Cookie adminCookie = testLogin.signInWithCode(admin);

    start(adminCookie).andExpect(status().isBadGateway());

    session(adminCookie).andExpect(jsonPath("$.visitor").value("ADMIN"));
    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({"is_suspended", "is_deleted"})
  void AC9_onlyAnActiveUserCanBeImpersonated(String state) throws Exception {
    jdbcTemplate.update("UPDATE user_account SET " + state + " = true WHERE id = ?", user.id());

    start(testLogin.signInWithCode(admin)).andExpect(jsonPath("$.code").value("USER_NOT_ACTIVE"));

    verifyNoInteractions(smtp2GoClient);
    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  @Test
  void AC10_stoppingReturnsToTheAdminsLoginWithItsOldCode() throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, Duration.ofMinutes(11), NOW);

    Cookie adminCookie =
        newCookie(send(HttpMethod.POST, STOP, "", cookie).andExpect(status().isNoContent()));

    session(adminCookie)
        .andExpect(jsonPath("$.visitor").value("ADMIN"))
        .andExpect(jsonPath("$.impersonation").isEmpty());
    session(cookie).andExpect(jsonPath("$.visitor").value("GUEST"));
    mockMvc.perform(get(ACCOUNT).cookie(adminCookie)).andExpect(status().isForbidden());
    mockMvc.perform(get("/api/v1/admin/admins/own").cookie(adminCookie)).andExpect(status().isOk());
    start(adminCookie).andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));
    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_IMPERSONATION_ENDED"));
  }

  @Test
  void AC10_itEndsAfter30MinutesHoweverActiveTheAdminIs() throws Exception {
    Cookie almostOver = testLogin.impersonate(admin, user, NOW, Duration.ofMinutes(29));
    mockMvc.perform(get(ACCOUNT).cookie(almostOver)).andExpect(status().isOk());
    session(almostOver).andExpect(jsonPath("$.impersonation").isNotEmpty());

    Cookie over = testLogin.impersonate(admin, user, NOW, Duration.ofMinutes(30));

    assertOver(over);
  }

  @Test
  void AC10_theLimitsOfTheAdminsSessionKeepRunning() throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT max_inactive_interval FROM spring_session WHERE principal_name = ?",
                Integer.class,
                admin.toString()))
        .isEqualTo(30 * 60);

    jdbcTemplate.update(
        "UPDATE spring_session SET creation_time = ? WHERE principal_name = ?",
        System.currentTimeMillis() - Duration.ofHours(8).toMillis(),
        admin.toString());

    mockMvc.perform(get(ACCOUNT).cookie(cookie)).andExpect(status().isUnauthorized());
    session(cookie).andExpect(jsonPath("$.visitor").value("GUEST"));
  }

  @ParameterizedTest
  @CsvSource({
    "PUT, /api/v1/account/password, newPassword",
    "DELETE, /api/v1/account, ''",
    "POST, /api/v1/account/email-change, newEmail",
    "POST, /api/v1/account/two-factor/totp, ''",
    "POST, /api/v1/account/two-factor/totp/confirm, code",
    "DELETE, /api/v1/account/two-factor/totp, ''",
    "POST, /api/v1/account/two-factor/email-codes, ''",
    "POST, /api/v1/account/two-factor/email-codes/confirm, code",
    "DELETE, /api/v1/account/two-factor/email-codes, ''",
    "POST, /api/v1/login/email-code, ''"
  })
  void AC11_whatProtectsTheAccountIsRefused(String method, String path, String field)
      throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);
    String json = field.isEmpty() ? "" : "{\"%s\": \"new@example.com\"}".formatted(field);

    send(HttpMethod.valueOf(method), path, json, cookie)
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("IMPERSONATION_REFUSED"));

    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC11_anAdminCannotConfirmAnEmailChange() throws Exception {
    String token = oneUseLinkService.createEmailChangeLink(user.toString(), "new-" + email).value();
    String json = "{\"token\": \"%s\"}".formatted(token.substring(token.indexOf('#') + 1));
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    send(HttpMethod.POST, ACCOUNT + "/email-change/confirm", json, cookie)
        .andExpect(jsonPath("$.code").value("IMPERSONATION_REFUSED"));

    assertThat(userAccountService.getEmail(user)).isEqualTo(email);
  }

  /** Even with a right code, for example one that the User told the Admin. */
  @Test
  void AC11_theUsersCodeOpensNothingMore() throws Exception {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    totpService.confirmSetup(user, app.code());
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    mockMvc
        .perform(
            post("/api/v1/login/second-factor")
                .param("method", "TOTP")
                .param("code", app.nextCode())
                .cookie(cookie)
                .with(csrfToken()))
        .andExpect(status().isUnauthorized());

    send(HttpMethod.DELETE, ACCOUNT, "", cookie).andExpect(status().isForbidden());
  }

  @Test
  void AC12_everyChangeIsRecordedWithTheAdmin() throws Exception {
    long ham = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    String callsign = "KD" + ham % 10 + "TST";
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testLicenses.save(amateur(ham, callsign));
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);
    String claim = "{\"callsign\": \"%s\", \"address\": \"220 SE Green St\"}".formatted(callsign);
    String station = ACCOUNT + "/stations/" + ham;

    changeAll(
        cookie,
        List.of(
            json(put(PHONE_NUMBER), NEW_PHONE_NUMBER),
            json(put(ACCOUNT + "/preferences"), "{\"isDarkMode\": true}"),
            json(post(ACCOUNT + "/stations"), claim),
            json(put(ACCOUNT + "/current-station"), "{\"stationId\": %d}".formatted(ham)),
            json(put(station), "{\"district\": \"5\", \"version\": 0}"),
            json(delete(station), "")));

    assertThat(testAdminActions.on(user.id()))
        .hasSize(6)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(detailsOfRecords())
        .containsExactly(
            "Phone number",
            "Night mode",
            "Station claimed: " + ham,
            "Station chosen: " + ham,
            "Station details: " + ham,
            "Station released: " + ham);
  }

  @Test
  void AC12_aRefusedChangeLeavesNoRecord() throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    send(HttpMethod.PUT, PHONE_NUMBER, "{\"phoneNumber\": \"no number\"}", cookie)
        .andExpect(status().isBadRequest());
    send(HttpMethod.DELETE, ACCOUNT + "/stations/1", "", cookie).andExpect(status().isNotFound());

    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  @Test
  void AC12_whatTheUserChangesIsNotRecordedAsAnAdminsAction() throws Exception {
    testLogin.impersonate(admin, user, NOW, NOW);

    send(HttpMethod.PUT, PHONE_NUMBER, NEW_PHONE_NUMBER, testLogin.signIn(user))
        .andExpect(status().isOk());

    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({"is_suspended", "is_deleted"})
  void AC13_itEndsAtOnceIfTheUserIsBlocked(String state) throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    jdbcTemplate.update("UPDATE user_account SET " + state + " = true WHERE id = ?", user.id());

    assertOver(cookie);
  }

  /** What ends the Admin's logins ends this one too, or a stolen session would live on. */
  @Test
  void AC13_endingTheAdminsSessionsEndsItWithoutALoginLeft() throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    accountSessions.endAll(admin);

    mockMvc.perform(get(ACCOUNT).cookie(cookie)).andExpect(status().isUnauthorized());
    session(cookie).andExpect(jsonPath("$.visitor").value("GUEST"));
  }

  /** Removing the Admin at the moment of a request could leave a session behind. */
  @Test
  void AC13_aSessionThatOutlivesTheAdminOpensNothing() throws Exception {
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    jdbcTemplate.update("UPDATE admin_account SET is_deleted = true WHERE id = ?", admin.id());

    mockMvc.perform(get(ACCOUNT).cookie(cookie)).andExpect(status().isForbidden());
    Cookie left = newCookie(session(cookie));
    mockMvc.perform(get("/api/v1/admin/admins/own").cookie(left)).andExpect(status().isForbidden());
  }

  @Test
  void AC13_itReachesNoAdminPageAndNoOtherAccount() throws Exception {
    AccountName other = testUsers.add("other-" + email, PASSWORD);
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    mockMvc
        .perform(get("/api/v1/admin/admins/own").cookie(cookie))
        .andExpect(status().isForbidden());
    send(HttpMethod.POST, "/api/v1/admin/users/search", "{\"text\": \"\"}", cookie)
        .andExpect(status().isForbidden());
    send(HttpMethod.POST, "/api/v1/admin-setup/totp", "", cookie).andExpect(status().isForbidden());
    send(HttpMethod.POST, startPath(other), "", cookie).andExpect(status().isForbidden());

    session(cookie).andExpect(jsonPath("$.impersonation.userEmail").value(email));
    assertThat(testAdminActions.on(other.id())).isEmpty();
  }

  /** Also tries rules that are added later (see {@code ImpersonatedChangeRecordTest}). */
  @Test
  void AC11_AC12_AC13_everyRuleButThatForUsersRefusesAnImpersonator() throws Exception {
    List<String> passedRules = new ArrayList<>();

    testLogin.runWithCode(
        admin,
        () -> {
          accountSessions.startImpersonation(user);
          passedRules.addAll(passedRules());
        });

    assertThat(passedRules).containsExactlyInAnyOrder("user", "impersonating");
  }

  private List<String> passedRules() {
    Authentication login = SecurityContextHolder.getContext().getAuthentication();
    return Arrays.stream(AccessRules.class.getMethods())
        .filter(rule -> rule.getReturnType() == AuthorizationManager.class)
        .filter(rule -> ruleOf(rule).authorize(() -> login, this).isGranted())
        .map(Method::getName)
        .toList();
  }

  @SuppressWarnings("unchecked")
  private AuthorizationManager<Object> ruleOf(Method rule) {
    return (AuthorizationManager<Object>) ReflectionUtils.invokeMethod(rule, accessRules);
  }

  /** One browser has one identity (spec A2.5 AC12). */
  @Test
  void AC13_aCallsignSignInIsRefusedAndAnOldOneHasNoEffect() throws Exception {
    Cookie station = testStations.signInTemporarily("TEMP" + email.substring(0, 6).toUpperCase());
    Cookie cookie = testLogin.impersonate(admin, user, NOW, NOW);

    mockMvc
        .perform(get("/api/v1/session").cookie(cookie, station))
        .andExpect(jsonPath("$.visitor").value("USER"))
        .andExpect(jsonPath("$.stationCallsign").isEmpty());
    mockMvc
        .perform(
            json(post("/api/v1/station/temporary-sign-in"), "{\"callsign\": \"VISITOR\"}")
                .cookie(cookie))
        .andExpect(status().isConflict());
  }

  @Test
  void AC10_onlySomeoneWhoImpersonatesCanStop() throws Exception {
    send(HttpMethod.POST, STOP, "", testLogin.signIn(user)).andExpect(status().isForbidden());
    send(HttpMethod.POST, STOP, "", testLogin.signInWithCode(admin))
        .andExpect(status().isForbidden());

    assertThat(testAdminActions.on(user.id())).isEmpty();
  }

  /** Nothing works as the User any more, and the Admin is back in their own login. */
  private void assertOver(Cookie cookie) throws Exception {
    mockMvc
        .perform(get(ACCOUNT).cookie(cookie))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("IMPERSONATION_REFUSED"));
    send(HttpMethod.PUT, PHONE_NUMBER, NEW_PHONE_NUMBER, cookie).andExpect(status().isForbidden());
    Cookie adminCookie =
        newCookie(
            session(cookie)
                .andExpect(jsonPath("$.visitor").value("ADMIN"))
                .andExpect(jsonPath("$.impersonation").isEmpty()));
    mockMvc.perform(get("/api/v1/admin/admins/own").cookie(adminCookie)).andExpect(status().isOk());
    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_IMPERSONATION_ENDED"));
  }

  private List<String> detailsOfRecords() {
    return jdbcTemplate.queryForList(
        "SELECT detail FROM admin_action WHERE subject_id = ? ORDER BY id",
        String.class,
        user.id().toString());
  }

  private void changeAll(Cookie cookie, List<MockHttpServletRequestBuilder> changes)
      throws Exception {
    for (MockHttpServletRequestBuilder change : changes) {
      mockMvc.perform(change.cookie(cookie)).andExpect(status().is2xxSuccessful());
    }
  }

  private ResultActions start(Cookie adminCookie) throws Exception {
    return send(HttpMethod.POST, startPath(user), "", adminCookie);
  }

  private static String startPath(AccountName account) {
    return "/api/v1/admin/users/" + account.id() + "/impersonate";
  }

  private ResultActions session(Cookie cookie) throws Exception {
    return mockMvc.perform(get("/api/v1/session").cookie(cookie)).andExpect(status().isOk());
  }

  private ResultActions send(HttpMethod method, String path, String json, Cookie cookie)
      throws Exception {
    return mockMvc.perform(json(request(method, path), json).cookie(cookie));
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String json) {
    return request.contentType(MediaType.APPLICATION_JSON).content(json).with(csrfToken());
  }

  private static Cookie newCookie(ResultActions answer) {
    return answer.andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }
}
