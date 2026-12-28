package com.ncm.app.config.security;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestLogin;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class SecondFactorIntegrationTest extends IntegrationTest {

  private static final String SECOND_FACTOR = "/api/v1/login/second-factor";

  /** No such endpoint exists, so a fully logged-in Admin gets 404 and anyone else is refused. */
  private static final String ADMIN_PATH = "/api/v1/admin/anything";

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TotpService totpService;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;

  private AuthenticatorApp app;
  private List<String> recoveryCodes;

  @Autowired
  SecondFactorIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TotpService totpService,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.totpService = totpService;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void turnOnTotp() {
    app = new AuthenticatorApp(totpService.startSetup(admin, "admin@example.com").secret());
    recoveryCodes = totpService.confirmSetup(admin, app.code()).codes();
  }

  @Test
  void AC13_withoutTheSecondStepOnlyThatStepAndLogoutWork() throws Exception {
    Cookie cookie = testLogin.signIn(admin);

    openAdminPath(cookie)
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("SECOND_FACTOR_REQUIRED"));
    mockMvc
        .perform(post("/api/v1/logout").cookie(cookie).with(csrfToken()))
        .andExpect(status().isNoContent());
  }

  @Test
  void AC13_aRightTotpCodeCompletesTheLogin() throws Exception {
    Cookie cookie = enterRightCode(testLogin.signIn(admin), "TOTP", app.nextCode());

    openAdminPath(cookie).andExpect(status().isNotFound());
  }

  @Test
  void A22_AC26_anAdminsRecoveryCodeIsRecordedOnlyWhenItWorks() throws Exception {
    String code = recoveryCodes.getFirst();

    enterRightCode(testLogin.signIn(admin), "RECOVERY_CODE", code);
    assertCodeRefused(testLogin.signIn(admin), "RECOVERY_CODE", code, "CODE_WRONG");

    assertThat(testAdminActions.on(admin.id()))
        .containsExactly(by(admin, "ADMIN_RECOVERY_CODE_USED"));
  }

  @Test
  void AC11_aRecoveryCodeCompletesTheLoginOnce() throws Exception {
    String code = recoveryCodes.getFirst();
    Cookie cookie = enterRightCode(testLogin.signIn(admin), "RECOVERY_CODE", code);

    openAdminPath(cookie).andExpect(status().isNotFound());
    assertCodeRefused(testLogin.signIn(admin), "RECOVERY_CODE", code, "CODE_WRONG");
  }

  @Test
  void AC13_aWrongCodeLeavesTheSecondStepOpen() throws Exception {
    Cookie cookie = testLogin.signIn(admin);

    assertCodeRefused(cookie, "TOTP", "000", "CODE_WRONG");
    openAdminPath(cookie).andExpect(jsonPath("$.code").value("SECOND_FACTOR_REQUIRED"));
    enterRightCode(cookie, "TOTP", app.nextCode());
  }

  @Test
  void AC13_aGuestHasNoSecondStep() throws Exception {
    mockMvc
        .perform(
            post(SECOND_FACTOR)
                .param("method", "TOTP")
                .param("code", app.nextCode())
                .with(csrfToken()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void AC13_anUnknownMethodOrAMissingCodeIsRefused() throws Exception {
    Cookie cookie = testLogin.signIn(admin);

    assertCodeRefused(cookie, "NO_SUCH_METHOD", app.nextCode(), "CODE_WRONG");
    mockMvc
        .perform(post(SECOND_FACTOR).cookie(cookie).param("method", "TOTP").with(csrfToken()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("CODE_WRONG"));
  }

  @Test
  void AC3_theSecondStepNeedsACsrfToken() throws Exception {
    mockMvc
        .perform(post(SECOND_FACTOR).cookie(testLogin.signIn(admin)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
  }

  /** A new code must not restart the 8 hours of an Admin's session. */
  @Test
  void AC5_theSecondStepChangesTheSessionIdButKeepsTheSessionsAge() throws Exception {
    Cookie before = testLogin.signIn(admin);
    long loginTime = System.currentTimeMillis() - Duration.ofHours(7).toMillis();
    jdbcTemplate.update(
        "UPDATE spring_session SET creation_time = ? WHERE principal_name = ?",
        loginTime,
        admin.toString());

    Cookie after = enterRightCode(before, "TOTP", app.nextCode());

    assertThat(after.getValue()).isNotEqualTo(before.getValue());
    openAdminPath(before).andExpect(status().isUnauthorized());
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT creation_time FROM spring_session WHERE principal_name = ?",
                Long.class,
                admin.toString()))
        .containsExactly(loginTime);
  }

  @Test
  void AC15_after5WrongCodesEvenARightOneIsRefusedFor15Minutes() throws Exception {
    Cookie cookie = testLogin.signIn(admin);
    enterWrongCodes(cookie, 5);

    assertCodeRefused(cookie, "TOTP", app.nextCode(), "LOGIN_PAUSED");
    assertCodeRefused(cookie, "RECOVERY_CODE", recoveryCodes.getFirst(), "LOGIN_PAUSED");
    assertCodeRefused(testLogin.signIn(admin), "TOTP", app.nextCode(), "LOGIN_PAUSED");

    jdbcTemplate.update(
        "UPDATE login_attempt SET expires_at = expires_at - make_interval(mins => 15)");
    enterRightCode(cookie, "TOTP", app.nextCode());
  }

  @Test
  void AC15_aRightCodeClearsEarlierWrongOnes() throws Exception {
    Cookie cookie = testLogin.signIn(admin);
    enterWrongCodes(cookie, 4);
    Cookie loggedIn = enterRightCode(cookie, "TOTP", app.nextCode());

    enterWrongCodes(loggedIn, 4);
    enterRightCode(loggedIn, "RECOVERY_CODE", recoveryCodes.getFirst());
  }

  @Test
  void aCodeThatCanNotBeCheckedIsAnUnexpectedError() throws Exception {
    jdbcTemplate.update(
        "UPDATE totp_secret SET ciphertext = nonce WHERE account_name = ?", admin.toString());

    enterCode(testLogin.signIn(admin), "TOTP", app.nextCode())
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
        .andExpect(content().string(not(containsString(admin.toString()))));
  }

  @Test
  void turningOnTotpCompletesTheLoginOfThisSession() throws Exception {
    Cookie cookie = testLogin.signInWithCode(admin);

    openAdminPath(cookie).andExpect(status().isNotFound());
  }

  private void enterWrongCodes(Cookie cookie, int number) throws Exception {
    for (int i = 0; i < number; i++) {
      assertCodeRefused(cookie, "TOTP", "000", "CODE_WRONG");
    }
  }

  /** Returns the session cookie after the second step. */
  private Cookie enterRightCode(Cookie cookie, String method, String code) throws Exception {
    return enterCode(cookie, method, code)
        .andExpect(status().isNoContent())
        .andReturn()
        .getResponse()
        .getCookie(TestLogin.SESSION_COOKIE);
  }

  private void assertCodeRefused(Cookie cookie, String method, String code, String problemCode)
      throws Exception {
    enterCode(cookie, method, code)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(problemCode));
  }

  private ResultActions enterCode(Cookie cookie, String method, String code) throws Exception {
    return mockMvc.perform(
        post(SECOND_FACTOR)
            .cookie(cookie)
            .param("method", method)
            .param("code", code)
            .with(csrfToken()));
  }

  private ResultActions openAdminPath(Cookie cookie) throws Exception {
    return mockMvc.perform(get(ADMIN_PATH).cookie(cookie));
  }
}
