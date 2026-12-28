package com.ncm.app.config.security;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.service.login.ProtectedMethods;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

class AccountSessionsIntegrationTest extends IntegrationTest {

  private static final String SESSION = "/api/v1/session";

  private final AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());
  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final AccountSessions accountSessions;
  private final ProtectedMethods protectedMethods;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  AccountSessionsIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      AccountSessions accountSessions,
      ProtectedMethods protectedMethods,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.accountSessions = accountSessions;
    this.protectedMethods = protectedMethods;
    this.jdbcTemplate = jdbcTemplate;
  }

  /** Nothing about the session is in memory, so a restarted backend finds it again. */
  @Test
  void AC4_theSessionIsStoredInTheDatabase() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    assertThat(storedSessions(user)).isEqualTo(1);
    assertVisitor(cookie, "USER");
    jdbcTemplate.update("DELETE FROM spring_session WHERE principal_name = ?", user.toString());
    assertVisitor(cookie, "GUEST");
  }

  @Test
  void AC4_theCookieIsHttpOnlySecureAndSameSiteLax() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(cookie.getSecure()).isTrue();
    assertThat(cookie.getAttribute("SameSite")).isEqualToIgnoringCase("Lax");
    assertThat(cookie.getPath()).isEqualTo("/");
    assertThat(cookie.getDomain()).isNull();
  }

  @Test
  void AC4_theSessionIdChangesAtLoginAndTheOldSessionEnds() throws Exception {
    Cookie before = testLogin.signIn(user);

    Cookie after = testLogin.responseToSignIn(admin, before).getCookie(TestLogin.SESSION_COOKIE);

    assertThat(after.getValue()).isNotEqualTo(before.getValue());
    assertVisitor(before, "GUEST");
    assertVisitor(after, "ADMIN");
    assertThat(storedSessions(user)).isZero();
  }

  @Test
  void AC4_theCsrfTokenChangesAtLogin() throws Exception {
    MockHttpServletResponse response =
        testLogin.responseToSignIn(user, new Cookie("XSRF-TOKEN", "token-of-the-guest"));

    assertThat(response.getHeaders("Set-Cookie"))
        .filteredOn(cookie -> cookie.startsWith("XSRF-TOKEN="))
        .last()
        .asString()
        .matches("XSRF-TOKEN=[0-9a-f-]{36};.*");
  }

  /** So 2FA can be turned on right after sign-up, without entering the new password again. */
  @Test
  void AC10_signingInCountsAsEnteringThePasswordNow() throws Exception {
    testLogin.runWithoutCode(
        user,
        () -> assertThatCode(protectedMethods::userWithRecentLogin).doesNotThrowAnyException());
  }

  @Test
  void AC5_aUserSessionEndsAfter30DaysWithoutActivity() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    pass(Duration.ofDays(30).minusMinutes(5), user);
    assertVisitor(cookie, "USER");
    pass(Duration.ofDays(30), user);
    assertVisitor(cookie, "GUEST");
  }

  @Test
  void AC5_activityRenewsAUserSession() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    pass(Duration.ofDays(20), user);
    assertVisitor(cookie, "USER");
    pass(Duration.ofDays(20), user);
    assertVisitor(cookie, "USER");
  }

  @Test
  void AC5_aVisitRenewsTheCookieFor30Days() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    Cookie renewed =
        mockMvc
            .perform(get(SESSION).cookie(cookie))
            .andReturn()
            .getResponse()
            .getCookie(TestLogin.SESSION_COOKIE);

    assertThat(renewed.getValue()).isEqualTo(cookie.getValue());
    assertThat(renewed.getMaxAge()).isEqualTo((int) Duration.ofDays(30).toSeconds());
    assertThat(renewed.isHttpOnly()).isTrue();
  }

  @Test
  void AC5_anAdminSessionEndsAfter30MinutesWithoutActivity() throws Exception {
    Cookie cookie = testLogin.signIn(admin);

    pass(Duration.ofMinutes(29), admin);
    assertVisitor(cookie, "ADMIN");
    pass(Duration.ofMinutes(30), admin);
    assertVisitor(cookie, "GUEST");
  }

  @Test
  void AC5_anActiveAdminSessionEndsAfter8Hours() throws Exception {
    Cookie cookie = testLogin.signIn(admin);

    loggedInAgo(Duration.ofHours(8).minusMinutes(5), admin);
    assertVisitor(cookie, "ADMIN");
    loggedInAgo(Duration.ofHours(8), admin);
    assertVisitor(cookie, "GUEST");
    assertThat(storedSessions(admin)).isZero();
  }

  @Test
  void endAllLogsTheAccountOutEverywhereAndNoOtherAccount() throws Exception {
    Cookie phone = testLogin.signIn(user);
    Cookie laptop = testLogin.signIn(user);
    Cookie otherAccount = testLogin.signIn(admin);

    accountSessions.endAll(user);

    assertVisitor(phone, "GUEST");
    assertVisitor(laptop, "GUEST");
    assertVisitor(otherAccount, "ADMIN");
  }

  @Test
  void logoutEndsTheSession() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    mockMvc
        .perform(post("/api/v1/logout").cookie(cookie).with(csrfToken()))
        .andExpect(status().isNoContent());

    assertVisitor(cookie, "GUEST");
    assertThat(storedSessions(user)).isZero();
  }

  private void assertVisitor(Cookie sessionCookie, String visitor) throws Exception {
    mockMvc
        .perform(get(SESSION).cookie(sessionCookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.visitor").value(visitor));
  }

  /** Moves the account's last activity, and so its expiry, into the past. */
  private void pass(Duration time, AccountName account) {
    jdbcTemplate.update(
        """
        UPDATE spring_session
        SET last_access_time = last_access_time - ?, expiry_time = expiry_time - ?
        WHERE principal_name = ?
        """,
        time.toMillis(),
        time.toMillis(),
        account.toString());
  }

  private void loggedInAgo(Duration time, AccountName account) {
    jdbcTemplate.update(
        "UPDATE spring_session SET creation_time = ? WHERE principal_name = ?",
        System.currentTimeMillis() - time.toMillis(),
        account.toString());
  }

  private Integer storedSessions(AccountName account) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM spring_session WHERE principal_name = ?",
        Integer.class,
        account.toString());
  }
}
