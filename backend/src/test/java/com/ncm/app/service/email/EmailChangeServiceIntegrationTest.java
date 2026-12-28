package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.EmailCodeService;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * In this package because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class EmailChangeServiceIntegrationTest extends IntegrationTest {

  private static final String REQUEST = "/api/v1/account/email-change";
  private static final String CONFIRM = REQUEST + "/confirm";
  private static final String PASSWORD = "password-for-tests";
  private static final String NOTICE = "email-change-notice";
  private static final String LINK_EMAIL = "email-change-confirmation";
  private static final String IN_USE_EMAIL = "email-change-address-in-use";
  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final String email = UUID.randomUUID() + "@example.com";
  private final String newEmail = "new-" + email;

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestUsers testUsers;
  private final TestEmailKeys testEmailKeys;
  private final UserAccountService userAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final EmailCodeService emailCodeService;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName user;

  @Autowired
  EmailChangeServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestUsers testUsers,
      TestEmailKeys testEmailKeys,
      UserAccountService userAccountService,
      OneUseLinkService oneUseLinkService,
      EmailCodeService emailCodeService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testUsers = testUsers;
    this.testEmailKeys = testEmailKeys;
    this.userAccountService = userAccountService;
    this.oneUseLinkService = oneUseLinkService;
    this.emailCodeService = emailCodeService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addUserAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    user = testUsers.add(email, PASSWORD);
  }

  @Test
  void AC15_theNewAddressCountsOnlyAfterItsLinkIsConfirmed() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    assertSameAnswer(request(cookie, newEmail.toUpperCase()));
    List<OutgoingEmail> emails = sentEmails(2);
    assertEmail(emails.get(0), NOTICE, email);
    assertEmail(emails.get(1), LINK_EMAIL, newEmail);
    logIn(email).andExpect(status().isNoContent());

    confirm(cookie, tokenIn(emails.get(1).body().textBody())).andExpect(status().isNoContent());

    logIn(newEmail).andExpect(status().isNoContent());
    assertRefused(logIn(email), 401, "PASSWORD_WRONG");
  }

  @Test
  void AC15_anAddressWithAnAccountGetsTheSameAnswerAndOnlyItsOwnerIsTold() throws Exception {
    testUsers.add(newEmail, PASSWORD);

    assertSameAnswer(request(testLogin.signIn(user), newEmail));

    assertEmail(sentEmails(2).get(1), IN_USE_EMAIL, newEmail);
  }

  @Test
  void AC16_theAddressOfADeletedAccountCannotBeTakenEither() throws Exception {
    testUsers.delete(testUsers.add(newEmail, PASSWORD));

    assertSameAnswer(request(testLogin.signIn(user), newEmail));

    assertEmail(sentEmails(2).get(1), IN_USE_EMAIL, newEmail);
  }

  /** The email is held back until the answer has arrived, so the answer can't have waited. */
  @Test
  void AC15_theAnswerDoesNotWaitForTheEmailToTheNewAddress() throws Exception {
    CountDownLatch answered = new CountDownLatch(1);
    when(smtp2GoClient.send(any(), any()))
        .thenReturn("smtp2go-notice")
        .thenAnswer(call -> {
          answered.await();
          return "smtp2go-1";
        });

    try {
      assertSameAnswer(request(testLogin.signIn(user), newEmail));
      sentEmails(2);
    } finally {
      answered.countDown();
    }
  }

  /** Otherwise an earlier link that still works would show that the second address is in use. */
  @Test
  void AC15_everyNewRequestCancelsTheEarlierLink() throws Exception {
    testUsers.add(newEmail, PASSWORD);
    String earlierToken = newToken("earlier-" + email);
    Cookie cookie = testLogin.signIn(user);

    assertSameAnswer(request(cookie, newEmail));

    assertRefused(confirm(cookie, earlierToken), 422, "LINK_INVALID");
  }

  @Test
  void AC15_theAddressIsCheckedAgainWhenTheLinkIsUsed(CapturedOutput log) throws Exception {
    String token = newToken(newEmail);
    testUsers.add(newEmail, PASSWORD);

    assertRefused(confirm(testLogin.signIn(user), token), 422, "EMAIL_IN_USE");

    logIn(email).andExpect(status().isNoContent());
    assertThat(log.getAll()).doesNotContain(newEmail);
  }

  @Test
  void AC15_twoUsersWhoConfirmOneAddressAtTheSameTimeCannotBothGetIt(CapturedOutput log)
      throws Exception {
    AccountName other = testUsers.add("other-" + email, PASSWORD);
    Cookie cookie = testLogin.signIn(user);
    Cookie otherCookie = testLogin.signIn(other);
    String token = newToken(newEmail);
    String otherToken = tokenFor(other, newEmail);
    Callable<Integer> first = () -> statusOf(confirm(cookie, token));
    Callable<Integer> second = () -> statusOf(confirm(otherCookie, otherToken));

    try (ExecutorService browsers = Executors.newFixedThreadPool(2)) {
      List<Future<Integer>> statuses = browsers.invokeAll(List.of(first, second));
      assertThat(statuses).extracting(Future::resultNow).containsExactlyInAnyOrder(204, 422);
    }
    assertThat(log.getAll()).doesNotContain(newEmail);
  }

  @Test
  void AC15_theLinkWorksOnceAndFor24Hours() throws Exception {
    Cookie cookie = testLogin.signIn(user);
    String oldToken = newToken(newEmail);
    jdbcTemplate.update(
        "UPDATE one_use_link SET expires_at = expires_at - interval '24 hours' WHERE holder = ?",
        user.toString());
    assertRefused(confirm(cookie, oldToken), 422, "LINK_INVALID");

    String token = newToken(newEmail);
    confirm(cookie, token).andExpect(status().isNoContent());
    assertRefused(confirm(cookie, token), 422, "LINK_INVALID");
  }

  /** The new address may be a typing mistake, so its owner can be a stranger. */
  @Test
  void AC15_onlyTheUserWhoAskedCanUseTheLink() throws Exception {
    String token = newToken(newEmail);
    Cookie stranger = testLogin.signIn(testUsers.add("stranger-" + email, PASSWORD));

    assertRefused(mockMvc.perform(confirmRequest(token).with(csrfToken())), 401, "UNAUTHORIZED");
    assertRefused(confirm(stranger, token), 422, "LINK_INVALID");

    confirm(testLogin.signIn(user), token).andExpect(status().isNoContent());
  }

  @Test
  void AC15_whatWasSentToTheOldAddressStopsWorking() throws Exception {
    oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, user.toString());
    emailCodeService.createCode(user);

    confirm(testLogin.signIn(user), newToken(newEmail)).andExpect(status().isNoContent());

    assertThat(storedRows("one_use_link", "holder")).isZero();
    assertThat(storedRows("email_code", "account_name")).isZero();
  }

  @Test
  void AC15_theOwnAddressIsRefused() throws Exception {
    assertRefused(request(testLogin.signIn(user), email.toUpperCase()), 422, "EMAIL_UNCHANGED");

    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC15_AC20_ifTheOldAddressCannotBeToldNothingChangesAndTheUserCanAskAgain() throws Exception {
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-2");
    Cookie cookie = testLogin.signIn(user);

    assertRefused(request(cookie, newEmail), 502, "EMAIL_NOT_SENT");
    assertThat(storedRows("one_use_link", "holder")).isZero();

    assertSameAnswer(request(cookie, newEmail));
    assertEmail(sentEmails(3).get(2), LINK_EMAIL, newEmail);
  }

  @Test
  void AC20_aFailedEmailToTheNewAddressGivesTheSameAnswer(CapturedOutput log) throws Exception {
    when(smtp2GoClient.send(any(), any()))
        .thenReturn("smtp2go-1")
        .thenThrow(new EmailRefusedException("HTTP 500"));

    assertSameAnswer(request(testLogin.signIn(user), newEmail));

    await().untilAsserted(() -> assertThat(log).contains("A background email failed"));
    assertThat(log.getAll()).doesNotContain(email);
    logIn(email).andExpect(status().isNoContent());
  }

  @Test
  void AC17_aRequestNeedsARecentLoginAndConfirmingDoesNot() throws Exception {
    Cookie cookie = testLogin.signInWithOldPassword(user, Duration.ofMinutes(10));

    assertRefused(request(cookie, newEmail), 403, "RECENT_PASSWORD_REQUIRED");
    verifyNoInteractions(smtp2GoClient);
    confirm(cookie, newToken(newEmail)).andExpect(status().isNoContent());
  }

  @Test
  void AC17_with2faARequestNeedsARecentCodeAndConfirmingACompleteLogin() throws Exception {
    userAccountService.turnOnEmailCodes(user);
    Cookie oldCode = testLogin.signInWithOldCode(user, Duration.ofMinutes(10));

    assertRefused(request(oldCode, newEmail), 403, "RECENT_CODE_REQUIRED");
    String token = newToken(newEmail);
    assertRefused(confirm(testLogin.signIn(user), token), 403, "SECOND_FACTOR_REQUIRED");
    confirm(oldCode, token).andExpect(status().isNoContent());
  }

  @Test
  void A21_AC6_guestsAndAdminsAreRefused() throws Exception {
    Cookie admin = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, user.id()));

    assertRefused(mockMvc.perform(changeRequest(newEmail).with(csrfToken())), 401, "UNAUTHORIZED");
    assertRefused(request(admin, newEmail), 403, "FORBIDDEN");
    assertRefused(confirm(admin, newToken(newEmail)), 403, "FORBIDDEN");
  }

  private String newToken(String address) {
    return tokenFor(user, address);
  }

  private String tokenFor(AccountName account, String address) {
    return tokenIn(oneUseLinkService.createEmailChangeLink(account.toString(), address).value());
  }

  private ResultActions request(Cookie cookie, String address) throws Exception {
    return mockMvc.perform(changeRequest(address).cookie(cookie).with(csrfToken()));
  }

  private ResultActions confirm(Cookie cookie, String token) throws Exception {
    return mockMvc.perform(confirmRequest(token).cookie(cookie).with(csrfToken()));
  }

  private static MockHttpServletRequestBuilder changeRequest(String address) {
    return post(REQUEST)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"newEmail\": \"%s\"}".formatted(address));
  }

  private static MockHttpServletRequestBuilder confirmRequest(String token) {
    return post(CONFIRM)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\": \"%s\"}".formatted(token));
  }

  private ResultActions logIn(String address) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login")
            .param("email", address)
            .param("password", PASSWORD)
            .with(csrfToken()));
  }

  private static int statusOf(ResultActions response) {
    return response.andReturn().getResponse().getStatus();
  }

  private static void assertSameAnswer(ResultActions response) throws Exception {
    response.andExpect(status().isAccepted()).andExpect(content().string(""));
  }

  private static void assertRefused(ResultActions response, int status, String code)
      throws Exception {
    response.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
  }

  private List<OutgoingEmail> sentEmails(int number) {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS).times(number)).send(any(), sent.capture());
    return sent.getAllValues();
  }

  private static void assertEmail(OutgoingEmail sent, String templateKey, String address) {
    assertThat(sent.templateKey()).isEqualTo(templateKey);
    assertThat(sent.details().to()).containsExactly(address);
  }

  private long storedRows(String table, String accountColumn) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM " + table + " WHERE " + accountColumn + " = ?",
        Long.class,
        user.toString());
  }
}
