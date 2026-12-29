package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.account.SignUpRequest;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.SignUpService;
import com.ncm.app.service.account.UserAccountService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * In this package because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class SignUpServiceIntegrationTest extends IntegrationTest {

  private static final String PASSWORD = "password-for-tests";
  private static final String OTHER_PASSWORD = "other-password-for-tests";
  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final SignUpService signUpService;
  private final UserAccountService userAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final TestEmailKeys testEmailKeys;
  private final TestLogin testLogin;
  private final PasswordEncoder passwordEncoder;
  private final TransactionTemplate transactionTemplate;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  SignUpServiceIntegrationTest(
      MockMvc mockMvc,
      SignUpService signUpService,
      UserAccountService userAccountService,
      OneUseLinkService oneUseLinkService,
      TestEmailKeys testEmailKeys,
      TestLogin testLogin,
      PasswordEncoder passwordEncoder,
      TransactionTemplate transactionTemplate,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.signUpService = signUpService;
    this.userAccountService = userAccountService;
    this.oneUseLinkService = oneUseLinkService;
    this.testEmailKeys = testEmailKeys;
    this.testLogin = testLogin;
    this.passwordEncoder = passwordEncoder;
    this.transactionTemplate = transactionTemplate;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void setKeysAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @Test
  void AC8_aNewAddressGetsALink() throws Exception {
    assertSameAnswer(requestLink());

    assertThat(sentEmail().templateKey()).isEqualTo("sign-up-confirmation");
  }

  @Test
  void AC8_anAddressInUseGetsTheSameAnswerAndAnotherEmail() throws Exception {
    addUser();

    assertSameAnswer(requestLink());

    assertThat(sentEmail().templateKey()).isEqualTo("sign-up-account-exists");
  }

  @Test
  void AC8_theAddressOfASuspendedUserGetsTheSameAnswer() throws Exception {
    jdbcTemplate.update("UPDATE user_account SET is_suspended = true WHERE id = ?", addUser().id());

    assertSameAnswer(requestLink());

    assertThat(sentEmail().templateKey()).isEqualTo("sign-up-account-exists");
  }

  @Test
  void AC16_theAddressOfADeletedUserGetsTheSameAnswerAndNoLink() throws Exception {
    jdbcTemplate.update("UPDATE user_account SET is_deleted = true WHERE id = ?", addUser().id());

    assertSameAnswer(requestLink());

    assertThat(sentEmail().templateKey()).isEqualTo("sign-up-account-deleted");
  }

  /** The email is held back until the answer has arrived, so the answer can't have waited. */
  @Test
  void AC8_theAnswerDoesNotWaitForTheEmail() throws Exception {
    CountDownLatch answered = new CountDownLatch(1);
    when(smtp2GoClient.send(any(), any()))
        .thenAnswer(call -> {
          answered.await();
          return "smtp2go-1";
        });

    try {
      assertSameAnswer(requestLink());
      sentEmail();
      assertThat(logStatus()).isEqualTo("PENDING");
    } finally {
      answered.countDown();
    }
    await().untilAsserted(() -> assertThat(logStatus()).isEqualTo("SENT"));
  }

  @Test
  void AC8_AC20_aFailedEmailGivesTheSameAnswerAndCanBeAskedForAgain(CapturedOutput log)
      throws Exception {
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-2");

    assertSameAnswer(requestLink());
    await().untilAsserted(() -> assertThat(log).contains("A background email failed"));
    assertSameAnswer(requestLink());

    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS).times(2)).send(any(), any());
    assertThat(log.getAll()).doesNotContain(email);
  }

  @Test
  void AC19_aRequestInsideATransactionIsRefused() {
    assertThatExceptionOfType(IllegalTransactionStateException.class)
        .isThrownBy(() ->
            transactionTemplate.executeWithoutResult(
                status -> signUpService.requestLink(new SignUpRequest(email))));
    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC9_noAccountExistsBeforeThePasswordIsChosen() throws Exception {
    requestLink();
    sentEmail();

    assertThat(storedUsers()).isEmpty();
  }

  @Test
  void AC9_theEmailedLinkCreatesTheAccountAndLogsTheUserIn() throws Exception {
    requestLink();
    String token = tokenIn(sentEmail().body().textBody());

    ResultActions response =
        complete(token, PASSWORD, "+1 402 555 0100").andExpect(status().isNoContent());

    assertThat(storedUser()).containsEntry("phone_number", "+1 402-555-0100");
    assertPassword(PASSWORD);
    assertVisitor(sessionCookie(response), "USER");
  }

  @Test
  void AC9_theLinkWorksOnce() throws Exception {
    String token = newToken();
    complete(token, PASSWORD, null).andExpect(status().isNoContent());

    assertRefused(complete(token, OTHER_PASSWORD, null), "LINK_INVALID");
    assertPassword(PASSWORD);
  }

  @Test
  void AC9_theLinkWorksFor24Hours() throws Exception {
    String token = newToken();
    jdbcTemplate.update(
        "UPDATE one_use_link SET expires_at = expires_at - interval '24 hours' WHERE holder = ?",
        email);

    assertRefused(complete(token, PASSWORD, null), "LINK_INVALID");
    assertThat(storedUsers()).isEmpty();
  }

  @Test
  void AC9_aRefusedPasswordDoesNotUseUpTheLink() throws Exception {
    String token = newToken();

    assertRefused(complete(token, "too-short", null), "PASSWORD_TOO_SHORT");
    assertRefused(complete(token, LeakedPasswordStub.LEAKED_PASSWORD, null), "PASSWORD_LEAKED");

    complete(token, PASSWORD, null).andExpect(status().isNoContent());
  }

  @Test
  void AC9_afterOneLinkIsUsedTheOthersChangeNothingAndLogNobodyIn() throws Exception {
    String first = newToken();
    String second = newToken();
    complete(second, PASSWORD, null).andExpect(status().isNoContent());

    assertRefused(complete(first, OTHER_PASSWORD, "402-555-0199"), "EMAIL_IN_USE");

    assertThat(storedUser()).containsEntry("phone_number", null);
    assertPassword(PASSWORD);
  }

  @Test
  void AC16_anEarlierLinkDoesNotReplaceADeletedAccount() throws Exception {
    String token = newToken();
    jdbcTemplate.update("UPDATE user_account SET is_deleted = true WHERE id = ?", addUser().id());

    assertRefused(complete(token, PASSWORD, null), "EMAIL_IN_USE");
    assertThat(storedUser()).containsEntry("is_deleted", true);
  }

  @Test
  void AC9_twoLinksUsedAtTheSameTimeCreateOneAccount(CapturedOutput log) throws Exception {
    List<Callable<Integer>> requests =
        List.of(completeAndGetStatus(newToken()), completeAndGetStatus(newToken()));

    try (ExecutorService browsers = Executors.newFixedThreadPool(2)) {
      List<Future<Integer>> statuses = browsers.invokeAll(requests);
      assertThat(statuses).extracting(Future::resultNow).containsExactlyInAnyOrder(204, 422);
    }

    assertThat(storedUsers()).hasSize(1);
    assertThat(log.getAll()).doesNotContain(email);
  }

  @Test
  void AC4_completingTheSignUpEndsTheEarlierLoginInThatBrowser() throws Exception {
    Cookie admin = testLogin.signIn(new AccountName(AccountKind.ADMIN, UUID.randomUUID()));

    ResultActions response =
        mockMvc
            .perform(completeRequest(newToken(), PASSWORD, null).cookie(admin).with(csrfToken()))
            .andExpect(status().isNoContent());

    assertThat(sessionCookie(response).getValue()).isNotEqualTo(admin.getValue());
    assertVisitor(admin, "GUEST");
    assertVisitor(sessionCookie(response), "USER");
  }

  private ResultActions requestLink() throws Exception {
    return mockMvc.perform(
        post("/api/v1/sign-up/link")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\": \"%s\"}".formatted(email))
            .with(csrfToken()));
  }

  private ResultActions complete(String token, String password, String phoneNumber)
      throws Exception {
    return mockMvc.perform(completeRequest(token, password, phoneNumber).with(csrfToken()));
  }

  private Callable<Integer> completeAndGetStatus(String token) {
    return () -> complete(token, PASSWORD, null).andReturn().getResponse().getStatus();
  }

  private static MockHttpServletRequestBuilder completeRequest(
      String token, String password, String phoneNumber) {
    String phoneField =
        phoneNumber == null ? "" : ", \"phoneNumber\": \"%s\"".formatted(phoneNumber);
    return post("/api/v1/sign-up/complete")
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            "{\"token\": \"%s\", \"password\": \"%s\"%s}".formatted(token, password, phoneField));
  }

  private static void assertSameAnswer(ResultActions response) throws Exception {
    response.andExpect(status().isAccepted()).andExpect(content().string(""));
    assertThat(sessionCookie(response)).isNull();
  }

  private static void assertRefused(ResultActions response, String code) throws Exception {
    response.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value(code));
    assertThat(sessionCookie(response)).isNull();
  }

  private void assertVisitor(Cookie sessionCookie, String visitor) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(sessionCookie))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }

  private void assertPassword(String password) {
    String storedHash = (String) storedUser().get("password_hash");
    assertThat(passwordEncoder.matches(password, storedHash)).isTrue();
  }

  private static Cookie sessionCookie(ResultActions response) {
    return response.andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }

  private AccountName addUser() {
    return userAccountService.createUser(email, "{test}hash", null);
  }

  private String newToken() {
    return tokenIn(oneUseLinkService.createLink(LinkPurpose.SIGN_UP, email).value());
  }

  /** The only email, once it is handed to SMTP2Go. */
  private OutgoingEmail sentEmail() {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS)).send(any(), sent.capture());
    assertThat(sent.getValue().details().to()).containsExactly(email);
    return sent.getValue();
  }

  private String logStatus() {
    return jdbcTemplate.queryForObject(
        "SELECT status FROM email_log WHERE ? = ANY (to_addresses)", String.class, email);
  }

  private Map<String, Object> storedUser() {
    return storedUsers().getFirst();
  }

  private List<Map<String, Object>> storedUsers() {
    return jdbcTemplate.queryForList("SELECT * FROM user_account WHERE email = ?", email);
  }
}
