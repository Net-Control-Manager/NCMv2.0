package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.EmailCodeService;
import com.ncm.app.service.login.LoginPauseService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Spec A2.2 AC24: after a password reset, access to the mailbox alone doesn't open an account that
 * has an authenticator app.
 *
 * <p>In this package because {@link Smtp2GoClient}, which no test may really call, is only seen
 * here.
 */
class AppAfterPasswordResetIntegrationTest extends IntegrationTest {

  private static final String USER_LOGIN = "/api/v1/login";
  private static final String ADMIN_LOGIN = "/api/v1/admin/login";
  private static final String LOGIN_CODE = "/api/v1/login/email-code";
  private static final String TOTP = "/api/v1/account/two-factor/totp";
  private static final String EMAIL_CODES = "/api/v1/account/two-factor/email-codes";
  private static final String OLD_PASSWORD = "old-password-for-tests";
  private static final String NEW_PASSWORD = "new-password-for-tests";

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final OneUseLinkService oneUseLinkService;
  private final UserAccountService userAccountService;
  private final TotpService totpService;
  private final EmailCodeService emailCodeService;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;
  @MockitoSpyBean private LoginPauseService loginPauseService;

  private AuthenticatorApp app;
  private List<String> recoveryCodes;

  @Autowired
  AppAfterPasswordResetIntegrationTest(
      MockMvc mockMvc,
      OneUseLinkService oneUseLinkService,
      UserAccountService userAccountService,
      TotpService totpService,
      EmailCodeService emailCodeService,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.oneUseLinkService = oneUseLinkService;
    this.userAccountService = userAccountService;
    this.totpService = totpService;
    this.emailCodeService = emailCodeService;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.testEmailKeys = testEmailKeys;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void setKeysAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @Test
  void AC24_afterAResetNoEmailCodeIsOfferedOrSent() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);
    Cookie cookie = logIn(NEW_PASSWORD);

    assertBlocked(cookie);
    assertRefused(send(LOGIN_CODE, cookie), 422, "EMAIL_CODES_BLOCKED");

    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC24_aCodeRequestedBeforeTheResetIsRefusedAfterIt() throws Exception {
    AccountName user = addUserWithBothMethods();
    String code = emailCodeService.createCode(user).value();
    reset(user);
    Cookie cookie = logIn(NEW_PASSWORD);

    assertRefused(enterCode(cookie, "EMAIL", code), 401, "CODE_WRONG");

    assertBlocked(cookie);
  }

  @Test
  void AC24_oneLoginWithTheAppEndsTheRestriction() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);

    Cookie loggedIn = sessionCookie(enterCode(logIn(NEW_PASSWORD), "TOTP", app.nextCode()));

    assertNotBlocked(loggedIn, "NONE");
    assertLogsInWithEmailCode(user);
  }

  @Test
  void AC24_oneLoginWithARecoveryCodeEndsTheRestriction() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);

    Cookie loggedIn =
        sessionCookie(enterCode(logIn(NEW_PASSWORD), "RECOVERY_CODE", recoveryCodes.getFirst()));

    assertNotBlocked(loggedIn, "NONE");
    assertLogsInWithEmailCode(user);
  }

  @Test
  void AC24_wrongCodesDoNotEndTheRestriction() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);
    Cookie cookie = logIn(NEW_PASSWORD);

    assertRefused(enterCode(cookie, "TOTP", "not a code"), 401, "CODE_WRONG");
    assertRefused(enterCode(cookie, "RECOVERY_CODE", "not a code"), 401, "CODE_WRONG");

    assertBlocked(cookie);
  }

  @Test
  void AC24_anotherResetDoesNotEndTheRestriction() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);
    reset(user);

    assertBlocked(logIn(NEW_PASSWORD));
  }

  @Test
  void AC24_theRestrictionIsSavedTogetherWithTheNewPassword() throws Exception {
    AccountName user = addUserWithBothMethods();
    doThrow(new DataAccessResourceFailureException("no database"))
        .when(loginPauseService)
        .clearPasswordAttempts(any(), any(), any());

    mockMvc.perform(resetRequest(user)).andExpect(status().isInternalServerError());

    assertThat(mustUseApp(user)).isFalse();
  }

  /** The reset ends all sessions, but a login at the same moment could still start one. */
  @Test
  void AC24_aSessionWithAnEarlierCodeCannotConfirmSensitiveChanges() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);
    Cookie cookie = testLogin.signInWithCode(user);

    assertBlocked(cookie);
    assertNothingSensitiveIsAllowed(cookie);

    assertStillHasBothMethods(user);
    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC24_beforeTheAppIsUsedNo2faMethodCanBeChanged() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);
    Cookie cookie = logIn(NEW_PASSWORD);

    assertNothingSensitiveIsAllowed(cookie);

    assertStillHasBothMethods(user);
    assertBlocked(cookie);
  }

  @Test
  void AC24_aDeletedAndRestoredUserKeepsTheRestriction() throws Exception {
    AccountName user = addUserWithBothMethods();
    reset(user);

    userAccountService.deleteUser(user);
    AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
    TestLogin.callAs(admin, () -> userAccountService.restoreUser(user));

    assertBlocked(logIn(NEW_PASSWORD));
  }

  @Test
  void AC24_nothingShowsTheRestrictionBeforeThePasswordIsAccepted() throws Exception {
    AccountName user = addUserWithBothMethods();
    mockMvc
        .perform(resetRequest(user))
        .andExpect(status().isOk())
        .andExpect(content().json("{\"account\": \"USER\"}", JsonCompareMode.STRICT));

    assertRefused(passwordLogin(USER_LOGIN, OLD_PASSWORD), 401, "PASSWORD_WRONG");

    mockMvc
        .perform(get("/api/v1/session"))
        .andExpect(jsonPath("$.secondStepMethods", is(List.of())))
        .andExpect(jsonPath("$.areEmailCodesBlocked").value(false));
    assertRefused(mockMvc.perform(post(LOGIN_CODE).with(csrfToken())), 401, "UNAUTHORIZED");
  }

  @Test
  void AC24_aUserWithOnlyEmailCodesSeesNoChange() throws Exception {
    AccountName user = addUser();
    userAccountService.turnOnEmailCodes(user);

    reset(user);

    assertMethods(logIn(NEW_PASSWORD), "SECOND_FACTOR", false, "EMAIL");
    assertLogsInWithEmailCode(user);
  }

  /** Without email codes nothing is blocked, so the login page has nothing to explain. */
  @Test
  void AC24_aUserWithOnlyAnAppSeesNoChange() throws Exception {
    AccountName user = addUser();
    turnOnTotp(user);

    reset(user);

    assertMethods(logIn(NEW_PASSWORD), "SECOND_FACTOR", false, "TOTP", "RECOVERY_CODE");
  }

  @Test
  void AC24_aUserWithout2faSeesNoChange() throws Exception {
    AccountName user = addUser();

    reset(user);

    assertMethods(logIn(NEW_PASSWORD), "NONE", false);
  }

  @Test
  void AC24_anAdminSeesNoChange() throws Exception {
    AccountName admin = testAdmins.add(email, OLD_PASSWORD);
    turnOnTotp(admin);

    reset(admin);

    Cookie cookie = sessionCookie(passwordLogin(ADMIN_LOGIN, NEW_PASSWORD));
    assertMethods(cookie, "SECOND_FACTOR", false, "TOTP", "RECOVERY_CODE");
    Cookie loggedIn = sessionCookie(enterCode(cookie, "TOTP", app.nextCode()));
    assertMethods(loggedIn, "NONE", false, "TOTP", "RECOVERY_CODE");
  }

  /** Changing the password on the account page isn't a reset: it already needed a code. */
  @Test
  void AC24_aPasswordChangeOnTheAccountPageBlocksNothing() throws Exception {
    AccountName user = addUserWithBothMethods();

    mockMvc
        .perform(
            put("/api/v1/account/password")
                .cookie(testLogin.signInWithCode(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newPassword\": \"%s\"}".formatted(NEW_PASSWORD))
                .with(csrfToken()))
        .andExpect(status().isNoContent());

    assertNotBlocked(logIn(NEW_PASSWORD), "SECOND_FACTOR");
  }

  private AccountName addUser() {
    return testUsers.add(email, OLD_PASSWORD);
  }

  private AccountName addUserWithBothMethods() {
    AccountName user = addUser();
    turnOnTotp(user);
    userAccountService.turnOnEmailCodes(user);
    return user;
  }

  private void turnOnTotp(AccountName account) {
    app = new AuthenticatorApp(totpService.startSetup(account, email).secret());
    recoveryCodes = totpService.confirmSetup(account, app.code()).codes();
  }

  private void reset(AccountName account) throws Exception {
    mockMvc.perform(resetRequest(account)).andExpect(status().isOk());
  }

  private MockHttpServletRequestBuilder resetRequest(AccountName account) {
    String token =
        tokenIn(
            oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, account.toString()).value());
    return post("/api/v1/password-reset/complete")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\": \"%s\", \"password\": \"%s\"}".formatted(token, NEW_PASSWORD))
        .with(csrfToken());
  }

  private Cookie logIn(String password) throws Exception {
    return sessionCookie(passwordLogin(USER_LOGIN, password));
  }

  private ResultActions passwordLogin(String path, String password) throws Exception {
    return mockMvc.perform(
        post(path).param("email", email).param("password", password).with(csrfToken()));
  }

  private ResultActions enterCode(Cookie cookie, String method, String code) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login/second-factor")
            .cookie(cookie)
            .param("method", method)
            .param("code", code)
            .with(csrfToken()));
  }

  private ResultActions send(String path, Cookie cookie) throws Exception {
    return mockMvc.perform(post(path).cookie(cookie).with(csrfToken()));
  }

  private ResultActions confirm(String path, Cookie cookie, String code) throws Exception {
    return mockMvc.perform(
        post(path + "/confirm")
            .cookie(cookie)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\": \"%s\"}".formatted(code))
            .with(csrfToken()));
  }

  private ResultActions turnOff(String path, Cookie cookie) throws Exception {
    return mockMvc.perform(delete(path).cookie(cookie).with(csrfToken()));
  }

  private static Cookie sessionCookie(ResultActions response) throws Exception {
    return response
        .andExpect(status().isNoContent())
        .andReturn()
        .getResponse()
        .getCookie(TestLogin.SESSION_COOKIE);
  }

  private void assertLogsInWithEmailCode(AccountName user) throws Exception {
    Cookie cookie = logIn(NEW_PASSWORD);
    send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
    String code = emailCodeService.createCode(user).value();

    enterCode(cookie, "EMAIL", code).andExpect(status().isNoContent());
  }

  private void assertNothingSensitiveIsAllowed(Cookie cookie) throws Exception {
    String code = "SECOND_FACTOR_REQUIRED";
    assertRefused(send(EMAIL_CODES, cookie), 403, code);
    assertRefused(confirm(EMAIL_CODES, cookie, "123456"), 403, code);
    assertRefused(turnOff(EMAIL_CODES, cookie), 403, code);
    assertRefused(send(TOTP, cookie), 403, code);
    assertRefused(confirm(TOTP, cookie, "123456"), 403, code);
    assertRefused(turnOff(TOTP, cookie), 403, code);
    assertRefused(turnOff("/api/v1/account", cookie), 403, code);
    assertRefused(mockMvc.perform(get("/api/v1/account").cookie(cookie)), 403, code);
  }

  private void assertStillHasBothMethods(AccountName user) {
    assertThat(totpService.isOn(user)).isTrue();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT uses_email_codes FROM user_account WHERE id = ?", Boolean.class, user.id()))
        .isTrue();
  }

  private boolean mustUseApp(AccountName user) {
    return jdbcTemplate.queryForObject(
        "SELECT must_use_app FROM user_account WHERE id = ?", Boolean.class, user.id());
  }

  private void assertBlocked(Cookie cookie) throws Exception {
    assertMethods(cookie, "SECOND_FACTOR", true, "TOTP", "RECOVERY_CODE");
  }

  private void assertNotBlocked(Cookie cookie, String owedStep) throws Exception {
    assertMethods(cookie, owedStep, false, "TOTP", "RECOVERY_CODE", "EMAIL");
  }

  private void assertMethods(
      Cookie cookie, String owedStep, boolean areEmailCodesBlocked, String... methods)
      throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.owedStep").value(owedStep))
        .andExpect(jsonPath("$.areEmailCodesBlocked").value(areEmailCodesBlocked))
        .andExpect(jsonPath("$.secondStepMethods", is(List.of(methods))));
  }

  private static void assertRefused(ResultActions response, int status, String code)
      throws Exception {
    response.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
  }
}
