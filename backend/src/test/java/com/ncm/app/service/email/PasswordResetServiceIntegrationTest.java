package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.login.LoginPauseService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * In this package because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class PasswordResetServiceIntegrationTest extends IntegrationTest {

  private static final String USER_LINK = "/api/v1/password-reset/user-link";
  private static final String ADMIN_LINK = "/api/v1/password-reset/admin-link";
  private static final String USER_LOGIN = "/api/v1/login";
  private static final String ADMIN_LOGIN = "/api/v1/admin/login";
  private static final String OLD_PASSWORD = "old-password-for-tests";
  private static final String NEW_PASSWORD = "new-password-for-tests";
  private static final String ADDRESS = "192.0.2.1";
  private static final String OTHER_ADDRESS = "192.0.2.2";
  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final OneUseLinkService oneUseLinkService;
  private final TotpService totpService;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;
  @MockitoSpyBean private LoginPauseService loginPauseService;

  @Autowired
  PasswordResetServiceIntegrationTest(
      MockMvc mockMvc,
      OneUseLinkService oneUseLinkService,
      TotpService totpService,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.oneUseLinkService = oneUseLinkService;
    this.totpService = totpService;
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
  void AC13_aUserChoosesANewPasswordWithTheEmailedLink() throws Exception {
    addUser();
    assertSameAnswer(requestLink(USER_LINK, email.toUpperCase()));

    complete(tokenIn(sentText()), NEW_PASSWORD)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.account").value("USER"));

    assertLoginRefused(USER_LOGIN, OLD_PASSWORD, "PASSWORD_WRONG");
    logIn(USER_LOGIN, NEW_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC13_anAdminChoosesANewPasswordAndStillOwesACode() throws Exception {
    turnOnTotp(addAdmin());
    assertSameAnswer(requestLink(ADMIN_LINK, email));

    complete(tokenIn(sentText()), NEW_PASSWORD)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.account").value("ADMIN"));

    assertLoginRefused(ADMIN_LOGIN, OLD_PASSWORD, "PASSWORD_WRONG");
    assertOwesACode(logIn(ADMIN_LOGIN, NEW_PASSWORD));
  }

  @Test
  void AC3_aResetChangesOnlyTheKindOfAccountItWasAskedFor() throws Exception {
    addUser();
    turnOnTotp(addAdmin());

    requestLink(USER_LINK, email);
    String text = sentText();
    complete(tokenIn(text), NEW_PASSWORD).andExpect(status().isOk());

    assertThat(text).contains("your NCM User account");
    logIn(USER_LOGIN, NEW_PASSWORD).andExpect(status().isNoContent());
    logIn(ADMIN_LOGIN, OLD_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC13_anUnknownAddressGetsTheSameAnswerAndNoEmail() throws Exception {
    assertAnsweredButNothingSent(USER_LINK);
    assertAnsweredButNothingSent(ADMIN_LINK);
  }

  @Test
  void AC4_theUserRequestDoesNothingForAnAdminsAddress() throws Exception {
    turnOnTotp(addAdmin());

    assertAnsweredButNothingSent(USER_LINK);
  }

  @Test
  void AC4_theAdminRequestDoesNothingForAUsersAddress() throws Exception {
    addUser();

    assertAnsweredButNothingSent(ADMIN_LINK);
  }

  @Test
  void AC13_aSuspendedUserGetsTheSameAnswerAndNoLink() throws Exception {
    testUsers.suspend(addUser());

    assertAnsweredButNothingSent(USER_LINK);
  }

  @Test
  void AC13_aDeletedUserGetsTheSameAnswerAndNoLink() throws Exception {
    testUsers.delete(addUser());

    assertAnsweredButNothingSent(USER_LINK);
  }

  @Test
  void AC2_anAdminWhoHasNotCompletedTheSetupGetsNoLink() throws Exception {
    AccountName admin = addAdmin();
    totpService.startSetup(admin, email);

    assertAnsweredButNothingSent(ADMIN_LINK);
  }

  @Test
  void AC2_aLinkDoesNotWorkForAnAdminWhoHasNotCompletedTheSetup() throws Exception {
    AccountName admin = addAdmin();

    assertRefused(complete(newToken(admin), NEW_PASSWORD), "LINK_INVALID");

    logIn(ADMIN_LOGIN, OLD_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC13_aLinkStopsWorkingWhenTheUserIsSuspendedOrDeleted() throws Exception {
    AccountName user = addUser();
    String token = newToken(user);

    testUsers.suspend(user);
    assertRefused(complete(token, NEW_PASSWORD), "LINK_INVALID");
    testUsers.delete(user);
    assertRefused(complete(token, NEW_PASSWORD), "LINK_INVALID");
  }

  /** The email is held back until the answer has arrived, so the answer can't have waited. */
  @Test
  void AC13_theAnswerDoesNotWaitForTheEmail() throws Exception {
    addUser();
    CountDownLatch answered = new CountDownLatch(1);
    when(smtp2GoClient.send(any(), any()))
        .thenAnswer(call -> {
          answered.await();
          return "smtp2go-1";
        });

    try {
      assertSameAnswer(requestLink(USER_LINK, email));
      sentText();
      assertThat(logStatus()).isEqualTo("PENDING");
    } finally {
      answered.countDown();
    }
    await().untilAsserted(() -> assertThat(logStatus()).isEqualTo("SENT"));
  }

  @Test
  void AC13_AC20_aFailedEmailGivesTheSameAnswerAndCanBeAskedForAgain(CapturedOutput log)
      throws Exception {
    addUser();
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-2");

    assertSameAnswer(requestLink(USER_LINK, email));
    await().untilAsserted(() -> assertThat(log).contains("A background email failed"));
    assertSameAnswer(requestLink(USER_LINK, email));

    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS).times(2)).send(any(), any());
    assertThat(log.getAll()).doesNotContain(email);
  }

  @Test
  void AC13_theLinkWorksOnce() throws Exception {
    String token = newToken(addUser());
    complete(token, NEW_PASSWORD).andExpect(status().isOk());

    assertRefused(complete(token, "another-password-for-tests"), "LINK_INVALID");

    logIn(USER_LOGIN, NEW_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC13_aLinkUsedTwiceAtTheSameTimeWorksOnce() throws Exception {
    String token = newToken(addUser());
    Callable<Integer> request =
        () -> complete(token, NEW_PASSWORD).andReturn().getResponse().getStatus();

    try (ExecutorService browsers = Executors.newFixedThreadPool(2)) {
      List<Future<Integer>> statuses = browsers.invokeAll(List.of(request, request));
      assertThat(statuses).extracting(Future::resultNow).containsExactlyInAnyOrder(200, 422);
    }
  }

  @Test
  void AC13_theLinkWorksFor15Minutes() throws Exception {
    AccountName user = addUser();
    String token = newToken(user);
    jdbcTemplate.update(
        "UPDATE one_use_link SET expires_at = expires_at - interval '15 minutes' WHERE holder = ?",
        user.toString());

    assertRefused(complete(token, NEW_PASSWORD), "LINK_INVALID");
  }

  @Test
  void AC13_aNewLinkCancelsTheOldOne() throws Exception {
    AccountName user = addUser();
    String oldToken = newToken(user);
    String newToken = newToken(user);

    assertRefused(complete(oldToken, NEW_PASSWORD), "LINK_INVALID");
    complete(newToken, NEW_PASSWORD).andExpect(status().isOk());
  }

  @Test
  void AC13_aRefusedPasswordDoesNotUseUpTheLink() throws Exception {
    String token = newToken(addUser());

    assertRefused(complete(token, "too-short"), "PASSWORD_TOO_SHORT");
    assertRefused(complete(token, LeakedPasswordStub.LEAKED_PASSWORD), "PASSWORD_LEAKED");

    complete(token, NEW_PASSWORD).andExpect(status().isOk());
  }

  /** The pause is cleared last, so everything before it must be undone. */
  @Test
  void AC13_aFailedChangeKeepsTheOldPasswordAndTheLink() throws Exception {
    String token = newToken(addUser());
    doThrow(new DataAccessResourceFailureException("no database"))
        .doCallRealMethod()
        .when(loginPauseService)
        .clearPasswordAttempts(any(), any(), any());

    complete(token, NEW_PASSWORD).andExpect(status().isInternalServerError());

    assertLoginRefused(USER_LOGIN, NEW_PASSWORD, "PASSWORD_WRONG");
    complete(token, NEW_PASSWORD).andExpect(status().isOk());
  }

  @Test
  void AC13_aResetEndsAllSessionsOfThatAccountAndLogsNobodyIn() throws Exception {
    AccountName user = addUser();
    Cookie otherAccount = testLogin.signIn(testUsers.add("other-" + email, OLD_PASSWORD));
    Cookie thisBrowser = testLogin.signIn(user);
    Cookie otherBrowser = testLogin.signIn(user);

    ResultActions response =
        mockMvc.perform(completeRequest(newToken(user), NEW_PASSWORD).cookie(thisBrowser));

    response.andExpect(status().isOk());
    assertThat(sessionCookie(response)).isNull();
    assertVisitor(thisBrowser, "GUEST");
    assertVisitor(otherBrowser, "GUEST");
    assertVisitor(otherAccount, "USER");
  }

  @Test
  void AC13_aResetDoesNotSkipOrTurnOffAUsers2FA() throws Exception {
    AccountName user = addUser();
    turnOnTotp(user);

    complete(newToken(user), NEW_PASSWORD).andExpect(status().isOk());

    assertOwesACode(logIn(USER_LOGIN, NEW_PASSWORD));
  }

  @Test
  void AC15_aResetCancelsARequestedEmailChange() throws Exception {
    AccountName user = addUser();
    oneUseLinkService.createEmailChangeLink(user.toString(), "new-" + email);

    complete(newToken(user), NEW_PASSWORD).andExpect(status().isOk());

    assertThat(storedLinks(user)).isZero();
  }

  @Test
  void AC13_afterAResetTheLoginIsNoLongerPausedForThatInternetAddressOnly() throws Exception {
    AccountName user = addUser();
    for (int i = 0; i < 5; i++) {
      assertLoginRefused(USER_LOGIN, "wrong", "PASSWORD_WRONG");
      logIn(USER_LOGIN, "wrong", OTHER_ADDRESS);
    }
    assertLoginRefused(USER_LOGIN, OLD_PASSWORD, "LOGIN_PAUSED");

    complete(newToken(user), NEW_PASSWORD).andExpect(status().isOk());

    logIn(USER_LOGIN, NEW_PASSWORD).andExpect(status().isNoContent());
    logIn(USER_LOGIN, NEW_PASSWORD, OTHER_ADDRESS)
        .andExpect(jsonPath("$.code").value("LOGIN_PAUSED"));
  }

  @Test
  void AC13_askingForALinkOrARefusedLinkDoesNotEndThePause() throws Exception {
    addUser();
    for (int i = 0; i < 5; i++) {
      assertLoginRefused(USER_LOGIN, "wrong", "PASSWORD_WRONG");
    }

    requestLink(USER_LINK, email);
    sentText();
    assertRefused(complete("unknown", NEW_PASSWORD), "LINK_INVALID");

    assertLoginRefused(USER_LOGIN, OLD_PASSWORD, "LOGIN_PAUSED");
  }

  /** Otherwise someone who can read the emails could guess codes without end. */
  @Test
  void AC13_aResetDoesNotEndThePauseAfterWrongCodes() throws Exception {
    AccountName user = addUser();
    AuthenticatorApp app = turnOnTotp(user);
    for (int i = 0; i < 5; i++) {
      loginPauseService.countCodeAttempt(user);
    }

    complete(newToken(user), NEW_PASSWORD).andExpect(status().isOk());

    Cookie cookie = sessionCookie(logIn(USER_LOGIN, NEW_PASSWORD));
    mockMvc
        .perform(
            post("/api/v1/login/second-factor")
                .param("method", "TOTP")
                .param("code", app.nextCode())
                .cookie(cookie)
                .with(csrfToken()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("LOGIN_PAUSED"));
  }

  private AccountName addUser() {
    return testUsers.add(email, OLD_PASSWORD);
  }

  private AccountName addAdmin() {
    return testAdmins.add(email, OLD_PASSWORD);
  }

  private AuthenticatorApp turnOnTotp(AccountName account) {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(account, email).secret());
    totpService.confirmSetup(account, app.code());
    return app;
  }

  private String newToken(AccountName account) {
    return tokenIn(
        oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, account.toString()).value());
  }

  private ResultActions requestLink(String path, String emailAsTyped) throws Exception {
    return mockMvc.perform(
        post(path)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\": \"%s\"}".formatted(emailAsTyped))
            .with(csrfToken()));
  }

  private ResultActions complete(String token, String password) throws Exception {
    return mockMvc.perform(completeRequest(token, password));
  }

  private static MockHttpServletRequestBuilder completeRequest(String token, String password) {
    return post("/api/v1/password-reset/complete")
        .remoteAddress(ADDRESS)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\": \"%s\", \"password\": \"%s\"}".formatted(token, password))
        .with(csrfToken());
  }

  private ResultActions logIn(String path, String password) throws Exception {
    return logIn(path, password, ADDRESS);
  }

  private ResultActions logIn(String path, String password, String address) throws Exception {
    return mockMvc.perform(
        post(path)
            .remoteAddress(address)
            .param("email", email)
            .param("password", password)
            .with(csrfToken()));
  }

  private static void assertSameAnswer(ResultActions response) throws Exception {
    response.andExpect(status().isAccepted()).andExpect(content().string(""));
    assertThat(sessionCookie(response)).isNull();
  }

  /** Watches for a moment, because an email would be sent after the answer. */
  private void assertAnsweredButNothingSent(String path) throws Exception {
    assertSameAnswer(requestLink(path, email));

    await()
        .during(Duration.ofMillis(500))
        .untilAsserted(() -> verify(smtp2GoClient, never()).send(any(), any()));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM email_log WHERE ? = ANY (to_addresses)", Long.class, email))
        .isZero();
  }

  private void assertLoginRefused(String path, String password, String code) throws Exception {
    logIn(path, password)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(code));
  }

  private static void assertRefused(ResultActions response, String code) throws Exception {
    response.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value(code));
    assertThat(sessionCookie(response)).isNull();
  }

  private void assertOwesACode(ResultActions login) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(sessionCookie(login)))
        .andExpect(jsonPath("$.owedStep").value("SECOND_FACTOR"));
  }

  private void assertVisitor(Cookie sessionCookie, String visitor) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(sessionCookie))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }

  private static Cookie sessionCookie(ResultActions response) {
    return response.andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }

  /** The text of the only email, once it is handed to SMTP2Go. */
  private String sentText() {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS)).send(any(), sent.capture());
    assertThat(sent.getValue().details().to()).containsExactly(email);
    assertThat(sent.getValue().templateKey()).isEqualTo("password-reset");
    return sent.getValue().body().textBody();
  }

  private String logStatus() {
    return jdbcTemplate.queryForObject(
        "SELECT status FROM email_log WHERE ? = ANY (to_addresses)", String.class, email);
  }

  private long storedLinks(AccountName account) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM one_use_link WHERE holder = ?", Long.class, account.toString());
  }
}
