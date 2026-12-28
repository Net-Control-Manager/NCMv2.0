package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * The limit of emails per address in every request that has one (spec A2.2 AC25). In this package
 * because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
class EmailLimitIntegrationTest extends IntegrationTest {

  private static final String SIGN_UP = "/api/v1/sign-up/link";
  private static final String USER_RESET = "/api/v1/password-reset/user-link";
  private static final String ADMIN_RESET = "/api/v1/password-reset/admin-link";
  private static final String EMAIL_CHANGE = "/api/v1/account/email-change";
  private static final String LOGIN_CODE = "/api/v1/login/email-code";
  private static final String TURN_ON_EMAIL_CODES = "/api/v1/account/two-factor/email-codes";
  private static final String PASSWORD = "password-for-tests";
  private static final Pattern CODE = Pattern.compile("Your code is: (\\d{6})\\s");

  private final String email = UUID.randomUUID() + "@example.com";
  private final String newEmail = "new-" + email;

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestEmailKeys testEmailKeys;
  private final TotpService totpService;
  private final UserAccountService userAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final ThreadPoolTaskExecutor applicationTaskExecutor;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  EmailLimitIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestEmailKeys testEmailKeys,
      TotpService totpService,
      UserAccountService userAccountService,
      OneUseLinkService oneUseLinkService,
      ThreadPoolTaskExecutor applicationTaskExecutor) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testEmailKeys = testEmailKeys;
    this.totpService = totpService;
    this.userAccountService = userAccountService;
    this.oneUseLinkService = oneUseLinkService;
    this.applicationTaskExecutor = applicationTaskExecutor;
  }

  @BeforeEach
  void setKeysAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @Test
  void AC25_theFourthSignUpRequestGetsTheSameAnswerAndNoEmail() throws Exception {
    askInBackground(emailRequest(SIGN_UP, email));
    askInBackground(emailRequest(SIGN_UP, email));
    askInBackground(emailRequest(SIGN_UP, email.toUpperCase()));

    // With a wide letter E in the domain, which leads to the same mailbox.
    askInBackground(emailRequest(SIGN_UP, email.replace("@e", "@\uff45")));

    List<OutgoingEmail> emails = sentEmails(3);
    assertThat(emails).extracting(OutgoingEmail::templateKey).containsOnly("sign-up-confirmation");
    String firstLink = tokenIn(emails.getFirst().body().textBody());
    completeSignUp(firstLink).andExpect(status().isNoContent());
  }

  @Test
  void AC25_signUpForAnAddressInUseHasTheSameLimit() throws Exception {
    testUsers.add(email, PASSWORD);

    for (int i = 0; i < 4; i++) {
      askInBackground(emailRequest(SIGN_UP, email));
    }

    assertThat(sentEmails(3))
        .extracting(OutgoingEmail::templateKey)
        .containsOnly("sign-up-account-exists");
  }

  @Test
  void AC25_signUpRequestsAtTheSameTimeCannotGoOverTheLimit() throws Exception {
    long before = finishedTasks();

    assertThat(sendAtTheSameTime(() -> emailRequest(SIGN_UP, email), 20)).containsOnly(202);

    await().until(() -> finishedTasks() >= before + 20);
    sentEmails(3);
  }

  @Test
  void AC25_aRefusedResetRequestDoesNotCancelTheLinkThatWasSent() throws Exception {
    testUsers.add(email, PASSWORD);
    for (int i = 0; i < 4; i++) {
      askInBackground(emailRequest(USER_RESET, email));
    }

    String lastLink = tokenIn(sentEmails(3).getLast().body().textBody());

    mockMvc
        .perform(
            jsonRequest(
                "/api/v1/password-reset/complete",
                "{\"token\": \"%s\", \"password\": \"new-%s\"}".formatted(lastLink, PASSWORD)))
        .andExpect(status().isOk());
  }

  @Test
  void AC25_userAndAdminResetsForOneAddressAreCountedSeparately() throws Exception {
    testUsers.add(email, PASSWORD);
    turnOnTotp(testAdmins.add(email, PASSWORD));

    for (int i = 0; i < 4; i++) {
      askInBackground(emailRequest(USER_RESET, email));
    }
    sentEmails(3);
    for (int i = 0; i < 4; i++) {
      askInBackground(emailRequest(ADMIN_RESET, email));
    }

    sentEmails(6);
  }

  /** Otherwise the limit would work differently for an address with an account. */
  @Test
  void AC25_resetRequestsForAnAddressWithoutAnAccountCountToo() throws Exception {
    for (int i = 0; i < 3; i++) {
      askInBackground(emailRequest(USER_RESET, email));
    }
    testUsers.add(email, PASSWORD);

    askInBackground(emailRequest(USER_RESET, email));

    sentEmails(0);
  }

  @Test
  void AC25_theEleventhCodeIsRefusedAndTheLastOneKeepsWorking() throws Exception {
    Cookie cookie = signInWithEmailCodes();
    for (int i = 0; i < 10; i++) {
      mockMvc
          .perform(post(LOGIN_CODE).cookie(cookie).with(csrfToken()))
          .andExpect(status().isNoContent());
    }

    assertTooManyCodes(LOGIN_CODE, cookie);

    enterCode(cookie, "EMAIL", codeIn(sentEmails(10).getLast())).andExpect(status().isNoContent());
  }

  @Test
  void AC25_overTheLimitTheAppAndARecoveryCodeStillWork() throws Exception {
    AccountName user = testUsers.add(email, PASSWORD);
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    String recoveryCode = totpService.confirmSetup(user, app.code()).codes().getFirst();
    userAccountService.turnOnEmailCodes(user);
    Cookie withApp = testLogin.signIn(user);
    assertThat(sendAtTheSameTime(() -> post(LOGIN_CODE).cookie(withApp), 10)).containsOnly(204);

    assertTooManyCodes(LOGIN_CODE, withApp);

    enterCode(withApp, "TOTP", app.nextCode()).andExpect(status().isNoContent());
    enterCode(testLogin.signIn(user), "RECOVERY_CODE", recoveryCode)
        .andExpect(status().isNoContent());
  }

  @Test
  void AC25_codeRequestsAtTheSameTimeCannotGoOverTheLimit() throws Exception {
    Cookie cookie = signInWithEmailCodes();

    List<Integer> statuses = sendAtTheSameTime(() -> post(LOGIN_CODE).cookie(cookie), 20);

    assertThat(Collections.frequency(statuses, 204)).isEqualTo(10);
    assertThat(Collections.frequency(statuses, 422)).isEqualTo(10);
    sentEmails(10);
  }

  @Test
  void AC25_codesForTurningEmailCodesOnAreInTheSameCount() throws Exception {
    AccountName user = testUsers.add(email, PASSWORD);
    Cookie cookie = testLogin.signIn(user);
    sendAtTheSameTime(() -> post(TURN_ON_EMAIL_CODES).cookie(cookie), 10);

    assertTooManyCodes(TURN_ON_EMAIL_CODES, cookie);
    userAccountService.turnOnEmailCodes(user);
    assertTooManyCodes(LOGIN_CODE, testLogin.signIn(user));

    sentEmails(10);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void AC25_emailChangesCountForTheNewAddressAcrossAccounts(boolean isInUse) throws Exception {
    if (isInUse) {
      testUsers.add(newEmail, PASSWORD);
    }
    for (int i = 0; i < 3; i++) {
      Cookie other = testLogin.signIn(testUsers.add(i + "-" + email, PASSWORD));
      askInBackground(emailRequest(EMAIL_CHANGE, newEmail).cookie(other));
    }
    sentEmails(6);
    AccountName user = testUsers.add(email, PASSWORD);
    String pending =
        tokenIn(
            oneUseLinkService.createEmailChangeLink(user.toString(), "pending-" + email).value());
    Cookie cookie = testLogin.signIn(user);

    assertSameAnswer(emailRequest(EMAIL_CHANGE, newEmail.toUpperCase()).cookie(cookie));

    // Neither the notice to the old address nor an email to the new one.
    sentEmails(6);
    mockMvc
        .perform(
            jsonRequest(EMAIL_CHANGE + "/confirm", "{\"token\": \"%s\"}".formatted(pending))
                .cookie(cookie))
        .andExpect(status().isNoContent());
  }

  @Test
  void AC20_failedEmailsDoNotCount() throws Exception {
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("HTTP 500"));
    for (int i = 0; i < 3; i++) {
      askInBackground(emailRequest(SIGN_UP, email));
    }
    sentEmails(3);

    acceptEmailsAgain();
    for (int i = 0; i < 4; i++) {
      askInBackground(emailRequest(SIGN_UP, email));
    }

    sentEmails(6);
  }

  @Test
  void AC20_aChangeWhoseEmailToTheNewAddressFailedDoesNotCount() throws Exception {
    Cookie cookie = testLogin.signIn(testUsers.add(email, PASSWORD));
    when(smtp2GoClient.send(any(), any()))
        .thenReturn("smtp2go-notice")
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-later");

    for (int i = 0; i < 5; i++) {
      askInBackground(emailRequest(EMAIL_CHANGE, newEmail).cookie(cookie), i < 4);
    }

    sentEmails(8);
  }

  private void askInBackground(MockHttpServletRequestBuilder request) throws Exception {
    askInBackground(request, true);
  }

  /** Waits for the background part, so that a missing email is really missing. */
  private void askInBackground(MockHttpServletRequestBuilder request, boolean hasBackgroundPart)
      throws Exception {
    long before = finishedTasks();
    assertSameAnswer(request);
    if (hasBackgroundPart) {
      await().until(() -> finishedTasks() > before);
    }
  }

  private long finishedTasks() {
    return applicationTaskExecutor.getThreadPoolExecutor().getCompletedTaskCount();
  }

  private void assertSameAnswer(MockHttpServletRequestBuilder request) throws Exception {
    mockMvc
        .perform(request.with(csrfToken()))
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));
  }

  private void assertTooManyCodes(String path, Cookie cookie) throws Exception {
    mockMvc
        .perform(post(path).cookie(cookie).with(csrfToken()))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TOO_MANY_EMAIL_CODES"));
  }

  private List<Integer> sendAtTheSameTime(
      Callable<MockHttpServletRequestBuilder> request, int number) throws Exception {
    Callable<Integer> send =
        () ->
            mockMvc.perform(request.call().with(csrfToken())).andReturn().getResponse().getStatus();
    try (ExecutorService browsers = Executors.newFixedThreadPool(number)) {
      return browsers.invokeAll(Collections.nCopies(number, send)).stream()
          .map(Future::resultNow)
          .toList();
    }
  }

  private static MockHttpServletRequestBuilder emailRequest(String path, String address) {
    String field = path.equals(EMAIL_CHANGE) ? "newEmail" : "email";
    return post(path)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"%s\": \"%s\"}".formatted(field, address));
  }

  private static MockHttpServletRequestBuilder jsonRequest(String path, String json) {
    return post(path).contentType(MediaType.APPLICATION_JSON).content(json).with(csrfToken());
  }

  private ResultActions completeSignUp(String token) throws Exception {
    return mockMvc.perform(
        jsonRequest(
            "/api/v1/sign-up/complete",
            "{\"token\": \"%s\", \"password\": \"%s\"}".formatted(token, PASSWORD)));
  }

  private ResultActions enterCode(Cookie cookie, String method, String code) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login/second-factor")
            .param("method", method)
            .param("code", code)
            .cookie(cookie)
            .with(csrfToken()));
  }

  private Cookie signInWithEmailCodes() throws Exception {
    AccountName user = testUsers.add(email, PASSWORD);
    userAccountService.turnOnEmailCodes(user);
    return testLogin.signIn(user);
  }

  private void turnOnTotp(AccountName account) {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(account, email).secret());
    totpService.confirmSetup(account, app.code());
  }

  private static String codeIn(OutgoingEmail sent) {
    Matcher matcher = CODE.matcher(sent.body().textBody());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }

  private void acceptEmailsAgain() {
    doReturn("smtp2go-2").when(smtp2GoClient).send(any(), any());
  }

  private List<OutgoingEmail> sentEmails(int number) {
    assertThat(mockingDetails(smtp2GoClient).getInvocations()).hasSize(number);
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, atLeast(0)).send(any(), sent.capture());
    return sent.getAllValues();
  }
}
