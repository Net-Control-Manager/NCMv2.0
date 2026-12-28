package com.ncm.app.service.account;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class AdminSetupServiceIntegrationTest extends IntegrationTest {

  private static final String START_TOTP = "/api/v1/admin-setup/totp";
  private static final String COMPLETE = "/api/v1/admin-setup/complete";
  private static final String INITIAL_PASSWORD = "initial-password-for-tests";
  private static final String NEW_PASSWORD = "new-password-for-tests";

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TotpService totpService;
  private final JdbcTemplate jdbcTemplate;

  private AccountName admin;
  private Cookie cookie;

  @Autowired
  AdminSetupServiceIntegrationTest(
      MockMvc mockMvc,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TotpService totpService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.totpService = totpService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void logInWithTheInitialPassword() throws Exception {
    admin = testAdmins.add(email, INITIAL_PASSWORD);
    cookie = sessionCookie(logIn(INITIAL_PASSWORD));
  }

  @Test
  void AC2_theApiSaysThatTheSetupIsOwed() throws Exception {
    assertOwedStep(cookie, "ADMIN_SETUP");
  }

  @Test
  void AC2_nothingElseIsAllowedBeforeTheSetup() throws Exception {
    startTotp();

    assertAdminPathsClosed(cookie);
  }

  @Test
  void AC2_theSetupSavesPasswordNameAndTotpAndCompletesTheLogin() throws Exception {
    AuthenticatorApp app = startTotp();

    ResultActions response = complete(NEW_PASSWORD, "Ada", app.code());

    response.andExpect(status().isOk()).andExpect(jsonPath("$.codes.length()").value(10));
    assertOwedStep(sessionCookie(response), "NONE");
    assertThat(storedName()).isEqualTo("Ada Example");
    logIn(INITIAL_PASSWORD).andExpect(status().isUnauthorized());
    assertOwedStep(sessionCookie(logIn(NEW_PASSWORD)), "SECOND_FACTOR");
  }

  /** Whoever else knew the initial password is out. */
  @Test
  void AC2_theSetupEndsTheAdminsOtherSessions() throws Exception {
    Cookie otherBrowser = sessionCookie(logIn(INITIAL_PASSWORD));

    complete(NEW_PASSWORD, "Ada", startTotp().code()).andExpect(status().isOk());

    mockMvc
        .perform(get("/api/v1/session").cookie(otherBrowser))
        .andExpect(jsonPath("$.visitor").value("GUEST"));
  }

  @Test
  void AC2_theInitialPasswordIsNotANewPassword() throws Exception {
    assertRefused(complete(INITIAL_PASSWORD, "Ada", startTotp().code()), 422, "PASSWORD_UNCHANGED");
  }

  @Test
  void AC2_theNewPasswordFollowsThePasswordRules() throws Exception {
    String code = startTotp().code();

    assertRefused(complete("too-short", "Ada", code), 422, "PASSWORD_TOO_SHORT");
    assertRefused(
        complete(LeakedPasswordStub.LEAKED_PASSWORD, "Ada", code), 422, "PASSWORD_LEAKED");
  }

  @Test
  void AC2_aWrongCodeChangesNothing() throws Exception {
    startTotp();

    assertRefused(complete(NEW_PASSWORD, "Ada", "wrong"), 422, "CODE_WRONG");
    logIn(INITIAL_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC2_theSetupNeedsAnAuthenticatorApp() throws Exception {
    assertRefused(complete(NEW_PASSWORD, "Ada", "123456"), 422, "CODE_WRONG");
  }

  @Test
  void AC2_theNameIsRequired() throws Exception {
    ResultActions response = complete(NEW_PASSWORD, " ", startTotp().code());

    assertRefused(response, 400, "BAD_REQUEST");
    response.andExpect(jsonPath("$.fieldErrors[0].field").value("firstName"));
  }

  /** Otherwise a stolen password would be enough to replace the authenticator app. */
  @Test
  void AC2_afterTheSetupItIsClosed() throws Exception {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(admin, email).secret());
    totpService.confirmSetup(admin, app.code());

    assertStatus(post(START_TOTP).cookie(cookie), 403);
    complete(NEW_PASSWORD, "Ada", app.nextCode()).andExpect(status().isForbidden());
    assertStatus(post(START_TOTP).cookie(testLogin.signInWithCode(admin)), 403);
  }

  @Test
  void AC2_guestsAndUsersCanNotUseTheSetup() throws Exception {
    Cookie user = testLogin.signIn(new AccountName(AccountKind.USER, UUID.randomUUID()));

    assertStatus(post(START_TOTP), 401);
    assertStatus(post(COMPLETE), 401);
    assertStatus(post(START_TOTP).cookie(user), 403);
    assertStatus(post(COMPLETE).cookie(user), 403);
  }

  private AuthenticatorApp startTotp() throws Exception {
    String body =
        mockMvc
            .perform(post(START_TOTP).cookie(cookie).with(csrfToken()))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return new AuthenticatorApp(JsonPath.read(body, "$.secret"));
  }

  private ResultActions complete(String newPassword, String firstName, String code)
      throws Exception {
    return mockMvc.perform(
        post(COMPLETE)
            .cookie(cookie)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"newPassword": "%s", "firstName": "%s", "lastName": "Example", "code": "%s"}
                """
                    .formatted(newPassword, firstName, code))
            .with(csrfToken()));
  }

  private ResultActions logIn(String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/login")
            .param("email", email)
            .param("password", password)
            .with(csrfToken()));
  }

  private static Cookie sessionCookie(ResultActions response) {
    return response.andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }

  private void assertOwedStep(Cookie sessionCookie, String owedStep) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(sessionCookie))
        .andExpect(jsonPath("$.visitor").value("ADMIN"))
        .andExpect(jsonPath("$.owedStep").value(owedStep));
  }

  private void assertAdminPathsClosed(Cookie sessionCookie) throws Exception {
    mockMvc
        .perform(get("/api/v1/admin/anything").cookie(sessionCookie))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("SECOND_FACTOR_REQUIRED"));
  }

  private void assertRefused(ResultActions response, int status, String code) throws Exception {
    response.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    assertOwedStep(cookie, "ADMIN_SETUP");
  }

  private void assertStatus(MockHttpServletRequestBuilder request, int status) throws Exception {
    mockMvc.perform(request.with(csrfToken())).andExpect(status().is(status));
  }

  private String storedName() {
    return jdbcTemplate.queryForObject(
        "SELECT first_name || ' ' || last_name FROM admin_account WHERE id = ?",
        String.class,
        admin.id());
  }
}
