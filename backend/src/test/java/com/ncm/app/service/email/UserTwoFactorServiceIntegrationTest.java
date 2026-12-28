package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * In this package because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class UserTwoFactorServiceIntegrationTest extends IntegrationTest {

  private static final String LOGIN_CODE = "/api/v1/login/email-code";
  private static final String TOTP = "/api/v1/account/two-factor/totp";
  private static final String TOTP_CONFIRM = TOTP + "/confirm";
  private static final String EMAIL_CODES = "/api/v1/account/two-factor/email-codes";
  private static final String EMAIL_CODES_CONFIRM = EMAIL_CODES + "/confirm";
  private static final Pattern CODE = Pattern.compile("Your code is: (\\d{6})\\s");

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestUsers testUsers;
  private final TestEmailKeys testEmailKeys;
  private final TotpService totpService;
  private final UserAccountService userAccountService;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName user;

  @Autowired
  UserTwoFactorServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestUsers testUsers,
      TestEmailKeys testEmailKeys,
      TotpService totpService,
      UserAccountService userAccountService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testUsers = testUsers;
    this.testEmailKeys = testEmailKeys;
    this.totpService = totpService;
    this.userAccountService = userAccountService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addUserAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    user = testUsers.add(email, "password-for-tests");
  }

  @Test
  void A22_AC12_emailCodesAreOnOnlyAfterARightCode() throws Exception {
    Cookie cookie = testLogin.signIn(user);
    send(EMAIL_CODES, cookie).andExpect(status().isNoContent());
    String code = emailedCode();

    assertRefused(confirm(EMAIL_CODES_CONFIRM, cookie, wrongCodeFor(code)), 422, "CODE_WRONG");
    assertMethods(cookie);

    Cookie confirmed = newCookie(confirm(EMAIL_CODES_CONFIRM, cookie, code));
    assertMethods(confirmed, "EMAIL");
    assertOwedStep(confirmed, "NONE");
    assertOwedStep(testLogin.signIn(user), "SECOND_FACTOR");
  }

  @Test
  void A22_AC12_totpIsOnOnlyAfterARightCodeAndGivesRecoveryCodes() throws Exception {
    Cookie cookie = testLogin.signIn(user);
    AuthenticatorApp app = new AuthenticatorApp(startTotp(cookie));

    assertRefused(confirm(TOTP_CONFIRM, cookie, "000"), 422, "CODE_WRONG");
    assertMethods(cookie);

    ResultActions response =
        confirm(TOTP_CONFIRM, cookie, app.code())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.codes.length()").value(10));
    Cookie confirmed = sessionCookie(response);
    assertMethods(confirmed, "TOTP", "RECOVERY_CODE");
    assertOwedStep(confirmed, "NONE");
  }

  @Test
  void A22_AC12_withBothOnTheUserCanChooseEitherAtLogin() throws Exception {
    AuthenticatorApp app = turnOnTotp();
    userAccountService.turnOnEmailCodes(user);

    Cookie withEmail = testLogin.signIn(user);
    assertMethods(withEmail, "TOTP", "RECOVERY_CODE", "EMAIL");
    send(LOGIN_CODE, withEmail).andExpect(status().isNoContent());
    assertOwedStep(newCookie(enterCode(withEmail, "EMAIL", emailedCode())), "NONE");

    Cookie withApp = testLogin.signIn(user);
    assertOwedStep(newCookie(enterCode(withApp, "TOTP", app.nextCode())), "NONE");
  }

  @Test
  void A22_AC12_noCodeIsSentUntilTheUserAsksForOne() throws Exception {
    userAccountService.turnOnEmailCodes(user);

    assertOwedStep(testLogin.signIn(user), "SECOND_FACTOR");

    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC12_aCodeWorksOnce() throws Exception {
    Cookie cookie = askForLoginCode();
    String code = emailedCode();
    newCookie(enterCode(cookie, "EMAIL", code));

    assertRefused(enterCode(testLogin.signIn(user), "EMAIL", code), 401, "CODE_WRONG");
  }

  @Test
  void AC12_aCodeWorksFor10Minutes() throws Exception {
    Cookie cookie = askForLoginCode();
    moveCodeBack(Duration.ofMinutes(10));
    assertRefused(enterCode(cookie, "EMAIL", emailedCode()), 401, "CODE_WRONG");

    send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
    moveCodeBack(Duration.ofMinutes(9));
    newCookie(enterCode(cookie, "EMAIL", emailedCode()));
  }

  @Test
  void AC12_aCodeWorksOnlyForItsOwnAccount() throws Exception {
    askForLoginCode();
    String code = emailedCode();
    AccountName other = testUsers.add("other-" + email, "password-for-tests");
    userAccountService.turnOnEmailCodes(other);

    assertRefused(enterCode(testLogin.signIn(other), "EMAIL", code), 401, "CODE_WRONG");
  }

  @Test
  void AC12_aNewCodeCancelsTheOldOne() throws Exception {
    Cookie cookie = askForLoginCode();
    String first = emailedCode();
    String second = first;
    while (second.equals(first)) {
      send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
      second = emailedCode();
    }

    assertRefused(enterCode(cookie, "EMAIL", first), 401, "CODE_WRONG");
    newCookie(enterCode(cookie, "EMAIL", second));
  }

  /** The right TOTP code clears the account's count, so only the email code's own limit is left. */
  @Test
  void AC12_5WrongAttemptsEndTheCode() throws Exception {
    AuthenticatorApp app = turnOnTotp();
    Cookie cookie = askForLoginCode();
    String code = emailedCode();
    enterWrongCodes(cookie, code, 4);
    Cookie loggedIn = newCookie(enterCode(cookie, "TOTP", app.nextCode()));
    enterWrongCodes(loggedIn, code, 1);

    assertRefused(enterCode(loggedIn, "EMAIL", code), 401, "CODE_WRONG");
  }

  @Test
  void AC15_newCodesGiveNoNewAttempts() throws Exception {
    Cookie cookie = askForLoginCode();
    enterWrongCodes(cookie, emailedCode(), 3);
    send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
    enterWrongCodes(cookie, emailedCode(), 2);

    send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
    assertRefused(enterCode(cookie, "EMAIL", emailedCode()), 401, "LOGIN_PAUSED");
  }

  @Test
  void AC15_wrongCodesWhileTurningEmailCodesOnCountToo() throws Exception {
    Cookie cookie = testLogin.signIn(user);
    send(EMAIL_CODES, cookie).andExpect(status().isNoContent());
    String code = emailedCode();
    for (int i = 0; i < 5; i++) {
      assertRefused(confirm(EMAIL_CODES_CONFIRM, cookie, wrongCodeFor(code)), 422, "CODE_WRONG");
    }

    assertRefused(confirm(EMAIL_CODES_CONFIRM, cookie, code), 401, "LOGIN_PAUSED");
  }

  @Test
  void AC12_onlyAHashOfTheCodeIsStoredAndTheEmailLogHidesIt() throws Exception {
    askForLoginCode();
    String code = emailedCode();

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT code_hash FROM email_code WHERE account_name = ?",
                String.class,
                user.toString()))
        .startsWith("{bcrypt}");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT text_body FROM email_log WHERE ? = ANY (to_addresses)",
                String.class,
                email))
        .contains("[hidden]")
        .doesNotContain(code);
  }

  /** Otherwise a stolen password alone would be enough to choose the easier way. */
  @Test
  void AC13_aUserWithoutEmailCodesGetsNoneAtLogin() throws Exception {
    turnOnTotp();

    assertRefused(send(LOGIN_CODE, testLogin.signIn(user)), 422, "EMAIL_CODES_OFF");

    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC13_aCodeForTurningEmailCodesOnIsNoSecondStep() throws Exception {
    turnOnTotp();
    send(EMAIL_CODES, testLogin.signInWithCode(user)).andExpect(status().isNoContent());

    assertRefused(enterCode(testLogin.signIn(user), "EMAIL", emailedCode()), 401, "CODE_WRONG");
  }

  @Test
  void AC5_anAdminGetsNoEmailCodes() throws Exception {
    Cookie admin = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, user.id()));
    userAccountService.turnOnEmailCodes(user);

    assertRefused(send(LOGIN_CODE, admin), 403, "FORBIDDEN");
    assertRefused(send(EMAIL_CODES, admin), 403, "FORBIDDEN");
    assertRefused(turnOff(TOTP, admin), 403, "FORBIDDEN");
    assertRefused(turnOff(EMAIL_CODES, admin), 403, "FORBIDDEN");
    assertRefused(enterCode(admin, "EMAIL", "123456"), 401, "CODE_WRONG");
    assertMethods(admin);
  }

  @ParameterizedTest
  @ValueSource(strings = {TOTP_CONFIRM, EMAIL_CODES_CONFIRM})
  void A21_AC8_aMissingCodeIsNamed(String path) throws Exception {
    mockMvc
        .perform(
            post(path)
                .cookie(testLogin.signIn(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .with(csrfToken()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("code"));
  }

  @ParameterizedTest
  @ValueSource(strings = {LOGIN_CODE, TOTP, TOTP_CONFIRM, EMAIL_CODES, EMAIL_CODES_CONFIRM})
  void A21_AC6_aGuestIsRefused(String path) throws Exception {
    assertRefused(mockMvc.perform(post(path).with(csrfToken())), 401, "UNAUTHORIZED");
  }

  @Test
  void AC17_without2faTurningItOnNeedsThePasswordFromTheLast10Minutes() throws Exception {
    Cookie cookie = testLogin.signInWithOldPassword(user, Duration.ofMinutes(10));

    assertAllRefused(cookie, "RECENT_PASSWORD_REQUIRED");
  }

  @Test
  void AC17_withEmailCodesAnotherMethodNeedsACodeFromTheLast10Minutes() throws Exception {
    userAccountService.turnOnEmailCodes(user);

    assertAllRefused(testLogin.signIn(user), "SECOND_FACTOR_REQUIRED");
    assertAllRefused(
        testLogin.signInWithOldCode(user, Duration.ofMinutes(10)), "RECENT_CODE_REQUIRED");
    startTotp(testLogin.signInWithCode(user));
  }

  @Test
  void AC20_aFailedEmailGivesAClearErrorAndTheUserCanAskAgain() throws Exception {
    userAccountService.turnOnEmailCodes(user);
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-2");
    Cookie cookie = testLogin.signIn(user);

    assertRefused(send(LOGIN_CODE, cookie), 502, "EMAIL_NOT_SENT");

    send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
    newCookie(enterCode(cookie, "EMAIL", emailedCode()));
  }

  @Test
  void AC20_withoutExternalServiceKeysTheUserGetsTheSameClearError(CapturedOutput log)
      throws Exception {
    userAccountService.turnOnEmailCodes(user);
    testEmailKeys.remove();

    assertRefused(send(LOGIN_CODE, testLogin.signIn(user)), 502, "EMAIL_NOT_SENT");

    assertThat(log).contains("The email two-factor-code couldn't be sent");
    assertThat(log.getAll()).doesNotContain(email);
  }

  @ParameterizedTest
  @ValueSource(strings = {TOTP, EMAIL_CODES})
  void AC17_aGuestCannotTurnAMethodOff(String path) throws Exception {
    assertRefused(mockMvc.perform(delete(path).with(csrfToken())), 401, "UNAUTHORIZED");
  }

  @Test
  void AC14_turningTotpOffLeavesNoSecretAndNoRecoveryCode() throws Exception {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    String recoveryCode = totpService.confirmSetup(user, app.code()).codes().getFirst();
    userAccountService.turnOnEmailCodes(user);
    totpService.startSetup(user, email);
    Cookie cookie = testLogin.signInWithCode(user);

    turnOff(TOTP, cookie).andExpect(status().isNoContent());

    assertMethods(cookie, "EMAIL");
    assertThat(storedRows("totp_secret")).isZero();
    assertThat(storedRows("recovery_code")).isZero();
    Cookie newLogin = testLogin.signIn(user);
    assertOwedStep(newLogin, "SECOND_FACTOR");
    assertRefused(enterCode(newLogin, "TOTP", app.nextCode()), 401, "CODE_WRONG");
    assertRefused(enterCode(newLogin, "RECOVERY_CODE", recoveryCode), 401, "CODE_WRONG");
  }

  /** The code must not work later either, when email codes are turned on again. */
  @Test
  void AC14_turningEmailCodesOffCancelsACodeThatWasSent() throws Exception {
    turnOnTotp();
    Cookie waiting = askForLoginCode();
    String code = emailedCode();
    Cookie cookie = testLogin.signInWithCode(user);

    turnOff(EMAIL_CODES, cookie).andExpect(status().isNoContent());

    assertMethods(cookie, "TOTP", "RECOVERY_CODE");
    assertRefused(send(LOGIN_CODE, waiting), 422, "EMAIL_CODES_OFF");
    assertThat(storedRows("email_code")).isZero();
    userAccountService.turnOnEmailCodes(user);
    assertRefused(enterCode(waiting, "EMAIL", code), 401, "CODE_WRONG");
  }

  @Test
  void AC14_AC17_withoutAnyMethodThePasswordCountsAgain() throws Exception {
    userAccountService.turnOnEmailCodes(user);
    turnOff(EMAIL_CODES, testLogin.signInWithCode(user)).andExpect(status().isNoContent());

    Cookie cookie = testLogin.signIn(user);
    assertOwedStep(cookie, "NONE");
    startTotp(cookie);
    assertAllRefused(
        testLogin.signInWithOldPassword(user, Duration.ofMinutes(10)), "RECENT_PASSWORD_REQUIRED");
  }

  @Test
  void AC14_turningAMethodOffThatIsNotOnChangesNothing() throws Exception {
    turnOnTotp();
    Cookie cookie = testLogin.signInWithCode(user);

    turnOff(EMAIL_CODES, cookie).andExpect(status().isNoContent());

    assertMethods(cookie, "TOTP", "RECOVERY_CODE");
  }

  private long storedRows(String table) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM " + table + " WHERE account_name = ?", Long.class, user.toString());
  }

  private ResultActions turnOff(String path, Cookie cookie) throws Exception {
    return mockMvc.perform(delete(path).cookie(cookie).with(csrfToken()));
  }

  private Cookie askForLoginCode() throws Exception {
    userAccountService.turnOnEmailCodes(user);
    Cookie cookie = testLogin.signIn(user);
    send(LOGIN_CODE, cookie).andExpect(status().isNoContent());
    return cookie;
  }

  private AuthenticatorApp turnOnTotp() {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    totpService.confirmSetup(user, app.code());
    return app;
  }

  private String startTotp(Cookie cookie) throws Exception {
    String json =
        send(TOTP, cookie)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(json, "$.secret");
  }

  private void moveCodeBack(Duration age) {
    jdbcTemplate.update(
        "UPDATE email_code SET expires_at = expires_at - make_interval(secs => ?)"
            + " WHERE account_name = ?",
        age.toSeconds(),
        user.toString());
  }

  private void enterWrongCodes(Cookie cookie, String rightCode, int number) throws Exception {
    for (int i = 0; i < number; i++) {
      assertRefused(enterCode(cookie, "EMAIL", wrongCodeFor(rightCode)), 401, "CODE_WRONG");
    }
  }

  private static String wrongCodeFor(String rightCode) {
    return rightCode.equals("000000") ? "000001" : "000000";
  }

  /** The code in the latest email. */
  private String emailedCode() {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, atLeastOnce()).send(any(), sent.capture());
    assertThat(sent.getValue().details().to()).containsExactly(email);
    Matcher matcher = CODE.matcher(sent.getValue().body().textBody());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }

  private ResultActions send(String path, Cookie cookie) throws Exception {
    return mockMvc.perform(post(path).cookie(cookie).with(csrfToken()));
  }

  private ResultActions confirm(String path, Cookie cookie, String code) throws Exception {
    return mockMvc.perform(
        post(path)
            .cookie(cookie)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\": \"%s\"}".formatted(code))
            .with(csrfToken()));
  }

  private ResultActions enterCode(Cookie cookie, String method, String code) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login/second-factor")
            .cookie(cookie)
            .param("method", method)
            .param("code", code)
            .with(csrfToken()));
  }

  private static Cookie newCookie(ResultActions response) throws Exception {
    return sessionCookie(response.andExpect(status().isNoContent()));
  }

  private static Cookie sessionCookie(ResultActions response) {
    return response.andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }

  private void assertAllRefused(Cookie cookie, String code) throws Exception {
    assertRefused(send(TOTP, cookie), 403, code);
    assertRefused(confirm(TOTP_CONFIRM, cookie, "123456"), 403, code);
    assertRefused(send(EMAIL_CODES, cookie), 403, code);
    assertRefused(confirm(EMAIL_CODES_CONFIRM, cookie, "123456"), 403, code);
    assertRefused(turnOff(TOTP, cookie), 403, code);
    assertRefused(turnOff(EMAIL_CODES, cookie), 403, code);
  }

  private static void assertRefused(ResultActions response, int status, String code)
      throws Exception {
    response.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
  }

  private void assertMethods(Cookie cookie, String... methods) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.secondStepMethods", is(List.of(methods))));
  }

  private void assertOwedStep(Cookie cookie, String owedStep) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.owedStep").value(owedStep));
  }
}
