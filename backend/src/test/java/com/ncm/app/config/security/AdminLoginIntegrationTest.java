package com.ncm.app.config.security;

import static com.ncm.CsrfToken.csrfToken;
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
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@ExtendWith(OutputCaptureExtension.class)
class AdminLoginIntegrationTest extends IntegrationTest {

  private static final String LOGIN = "/api/v1/admin/login";
  private static final String PASSWORD = "right-password-for-tests";
  private static final String ADDRESS = "192.0.2.1";
  private static final String OTHER_ADDRESS = "192.0.2.2";

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TotpService totpService;
  private final JdbcTemplate jdbcTemplate;

  private AccountName admin;

  @Autowired
  AdminLoginIntegrationTest(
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
  void addAdmin() {
    admin = testAdmins.add(email, PASSWORD);
  }

  @Test
  void AC3_theRightPasswordOpensTheAdminAccountAndTheCodeCompletesTheLogin() throws Exception {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(admin, email).secret());
    totpService.confirmSetup(admin, app.code());

    Cookie cookie = logIn();
    assertSession(cookie, "ADMIN", "SECOND_FACTOR");

    assertSession(enterCode(cookie, "TOTP", app.nextCode()), "ADMIN", "NONE");
  }

  @Test
  void AC3_theEmailMayBeTypedDifferently() throws Exception {
    logIn(" " + email.toUpperCase() + " ", PASSWORD, ADDRESS).andExpect(status().isNoContent());
  }

  @Test
  void AC4_aWrongPasswordAndAnUnknownAddressGetTheSameAnswer() throws Exception {
    String wrongPassword = refusal(logIn(email, "wrong", ADDRESS));
    String unknownAddress = refusal(logIn("no-" + email, PASSWORD, ADDRESS));

    assertThat(wrongPassword).isEqualTo(unknownAddress);
  }

  @Test
  void AC4_missingFieldsAreRefusedLikeAWrongPassword() throws Exception {
    refusal(mockMvc.perform(post(LOGIN).with(csrfToken())));
  }

  @Test
  void AC4_loggingInAsAnAdminEndsAUsersSessionInThatBrowser() throws Exception {
    AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());
    Cookie userCookie = testLogin.signIn(user);

    Cookie adminCookie =
        sessionCookie(
            mockMvc.perform(
                post(LOGIN)
                    .cookie(userCookie)
                    .param("email", email)
                    .param("password", PASSWORD)
                    .with(csrfToken())));

    assertSession(userCookie, "GUEST", "NONE");
    assertSession(adminCookie, "ADMIN", "SECOND_FACTOR");
  }

  @Test
  void AC5_anEmailCodeIsNoSecondStepForAnAdmin() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/login/second-factor")
                .cookie(logIn())
                .param("method", "EMAIL")
                .param("code", "123456")
                .with(csrfToken()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("CODE_WRONG"));
  }

  @Test
  void AC5_withoutTotpAnAdminStillNeedsACode() throws Exception {
    mockMvc
        .perform(get("/api/v1/admin/anything").cookie(logIn()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("SECOND_FACTOR_REQUIRED"));
  }

  @Test
  void A21_AC3_theLoginNeedsACsrfToken() throws Exception {
    mockMvc
        .perform(post(LOGIN).param("email", email).param("password", PASSWORD))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
  }

  @Test
  void A21_AC14_after5WrongPasswordsTheRightOneIsRefusedFromThatAddressOnly() throws Exception {
    enterWrongPasswords(5);

    logIn(email, PASSWORD, ADDRESS)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("LOGIN_PAUSED"));
    logIn(email, PASSWORD, OTHER_ADDRESS).andExpect(status().isNoContent());
  }

  @Test
  void A21_AC14_theRightPasswordClearsEarlierWrongOnes() throws Exception {
    enterWrongPasswords(4);
    logIn();

    enterWrongPasswords(4);
    logIn();
  }

  @Test
  void theSessionHoldsNoEmailPasswordOrInternetAddress() throws Exception {
    logIn();

    byte[] storedLogin =
        jdbcTemplate.queryForObject(
            """
            SELECT attribute_bytes FROM spring_session_attributes
            JOIN spring_session ON session_primary_id = primary_id
            WHERE principal_name = ? AND attribute_name = 'SPRING_SECURITY_CONTEXT'
            """,
            byte[].class,
            admin.toString());
    assertThat(new String(storedLogin, StandardCharsets.ISO_8859_1))
        .contains(admin.toString())
        .doesNotContain(email)
        .doesNotContain(PASSWORD)
        .doesNotContain(ADDRESS);
  }

  /** PostgreSQL refuses text with a zero character, which stands in for any database error. */
  @Test
  void A21_AC21_aLoginThatCanNotBeCheckedIsLoggedWithoutTheEmail(CapturedOutput log)
      throws Exception {
    logIn("a\0" + email, PASSWORD, ADDRESS)
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
        .andExpect(content().string(not(containsString(email))));

    assertThat(log.getAll()).contains("Unexpected error").doesNotContain(email);
  }

  private void enterWrongPasswords(int number) throws Exception {
    for (int i = 0; i < number; i++) {
      refusal(logIn(email, "wrong", ADDRESS));
    }
  }

  private static String refusal(ResultActions response) throws Exception {
    return response
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("PASSWORD_WRONG"))
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private Cookie logIn() throws Exception {
    return sessionCookie(logIn(email, PASSWORD, ADDRESS));
  }

  private ResultActions logIn(String emailAsTyped, String password, String address)
      throws Exception {
    return mockMvc.perform(
        post(LOGIN)
            .remoteAddress(address)
            .param("email", emailAsTyped)
            .param("password", password)
            .with(csrfToken()));
  }

  private Cookie enterCode(Cookie cookie, String method, String code) throws Exception {
    return sessionCookie(
        mockMvc.perform(
            post("/api/v1/login/second-factor")
                .cookie(cookie)
                .param("method", method)
                .param("code", code)
                .with(csrfToken())));
  }

  private static Cookie sessionCookie(ResultActions response) throws Exception {
    return response
        .andExpect(status().isNoContent())
        .andReturn()
        .getResponse()
        .getCookie(TestLogin.SESSION_COOKIE);
  }

  private void assertSession(Cookie cookie, String visitor, String owedStep) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.visitor").value(visitor))
        .andExpect(jsonPath("$.owedStep").value(owedStep));
  }
}
