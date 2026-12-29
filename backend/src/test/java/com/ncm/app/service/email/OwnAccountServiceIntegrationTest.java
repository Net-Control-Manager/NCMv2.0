package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.login.EmailCodeService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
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
class OwnAccountServiceIntegrationTest extends IntegrationTest {

  private static final String ACCOUNT = "/api/v1/account";
  private static final String OLD_PASSWORD = "old-password-for-tests";
  private static final String NEW_PASSWORD = "new-password-for-tests";
  private static final Duration TEN_MINUTES = Duration.ofMinutes(10);
  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestUsers testUsers;
  private final TestEmailKeys testEmailKeys;
  private final UserAccountService userAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final EmailCodeService emailCodeService;
  private final TotpService totpService;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName user;

  @Autowired
  OwnAccountServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestUsers testUsers,
      TestEmailKeys testEmailKeys,
      UserAccountService userAccountService,
      OneUseLinkService oneUseLinkService,
      EmailCodeService emailCodeService,
      TotpService totpService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testUsers = testUsers;
    this.testEmailKeys = testEmailKeys;
    this.userAccountService = userAccountService;
    this.oneUseLinkService = oneUseLinkService;
    this.emailCodeService = emailCodeService;
    this.totpService = totpService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addUserAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    user = testUsers.add(email, OLD_PASSWORD);
  }

  @Test
  void AC14_aUserSeesTheirOwnAccount() throws Exception {
    mockMvc
        .perform(get(ACCOUNT).cookie(testLogin.signIn(user)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.phoneNumber").isEmpty())
        .andExpect(jsonPath("$.isDarkMode").isEmpty());
  }

  @Test
  void AC14_theOwnerChangesAndRemovesThePhoneNumber() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    changePhoneNumber(cookie, "{\"phoneNumber\": \"402-555-0100\"}").andExpect(status().isOk());
    assertAccount(cookie, "phoneNumber", "+1 402-555-0100");

    changePhoneNumber(cookie, "{}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.phoneNumber").isEmpty());
  }

  @Test
  void A24_AC4_aPhoneNumberIsSavedInInternationalFormWithItsExtension() throws Exception {
    Cookie cookie = testLogin.signIn(user);

    changePhoneNumber(cookie, "{\"phoneNumber\": \"(402) 555-0100 x12\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.phoneNumber").value("+1 402-555-0100 ext. 12"));
  }

  @Test
  void A24_AC4_anOldPhoneNumberStaysAsItIsUntilItIsChanged() throws Exception {
    jdbcTemplate.update(
        "UPDATE user_account SET phone_number = '555 1234' WHERE id = ?", user.id());
    Cookie cookie = testLogin.signIn(user);

    changeNightMode(cookie, true).andExpect(status().isOk());

    assertAccount(cookie, "phoneNumber", "555 1234");
  }

  @Test
  void AC18_nightModeIsSavedForTheUsersNextDevice() throws Exception {
    Cookie phone = testLogin.signIn(user);
    Cookie laptop = testLogin.signIn(user);

    changeNightMode(phone, true).andExpect(status().isOk());
    assertAccount(laptop, "isDarkMode", true);
    changeNightMode(phone, false).andExpect(status().isOk());
    assertAccount(laptop, "isDarkMode", false);
  }

  /** AC17 doesn't name them: they give nobody access to the account. */
  @Test
  void AC17_thePhoneNumberAndNightModeNeedNoRecentLogin() throws Exception {
    Cookie cookie = testLogin.signInWithOldPassword(user, TEN_MINUTES);

    changePhoneNumber(cookie, "{\"phoneNumber\": \"402-555-0100\"}").andExpect(status().isOk());
    changeNightMode(cookie, true).andExpect(status().isOk());
  }

  @Test
  void AC17_without2faTheOtherChangesNeedThePasswordFromTheLast10Minutes() throws Exception {
    assertSensitiveChangesRefused(
        testLogin.signInWithOldPassword(user, TEN_MINUTES), "RECENT_PASSWORD_REQUIRED");
  }

  @Test
  void AC17_with2faTheOtherChangesNeedACodeFromTheLast10Minutes() throws Exception {
    userAccountService.turnOnEmailCodes(user);

    assertSensitiveChangesRefused(testLogin.signIn(user), "SECOND_FACTOR_REQUIRED");
    assertSensitiveChangesRefused(
        testLogin.signInWithOldCode(user, TEN_MINUTES), "RECENT_CODE_REQUIRED");
    changePassword(testLogin.signInWithCode(user), NEW_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void A21_AC13_aUserWhoOwesACodeCanDoNothingWithTheAccount() throws Exception {
    userAccountService.turnOnEmailCodes(user);
    Cookie cookie = testLogin.signIn(user);

    assertRefused(mockMvc.perform(get(ACCOUNT).cookie(cookie)), 403, "SECOND_FACTOR_REQUIRED");
    assertRefused(changePhoneNumber(cookie, "{}"), 403, "SECOND_FACTOR_REQUIRED");
    assertRefused(changeNightMode(cookie, true), 403, "SECOND_FACTOR_REQUIRED");
  }

  @Test
  void A21_AC6_guestsAndAdminsAreRefused() throws Exception {
    Cookie admin = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, user.id()));
    List<MockHttpServletRequestBuilder> requests =
        List.of(
            get(ACCOUNT),
            delete(ACCOUNT),
            json(put(ACCOUNT + "/phone-number"), "{}"),
            json(put(ACCOUNT + "/preferences"), "{\"isDarkMode\": true}"),
            json(put(ACCOUNT + "/password"), "{\"newPassword\": \"" + NEW_PASSWORD + "\"}"));

    for (MockHttpServletRequestBuilder request : requests) {
      assertRefused(mockMvc.perform(request.with(csrfToken())), 401, "UNAUTHORIZED");
      assertRefused(mockMvc.perform(request.cookie(admin)), 403, "FORBIDDEN");
    }
    logIn(OLD_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC14_aNewPasswordEndsTheOtherSessionsAndKeepsThisOne() throws Exception {
    Cookie thisBrowser = testLogin.signIn(user);
    Cookie otherBrowser = testLogin.signIn(user);

    changePassword(thisBrowser, NEW_PASSWORD).andExpect(status().isNoContent());

    assertVisitor(thisBrowser, "USER");
    assertVisitor(otherBrowser, "GUEST");
    assertRefused(logIn(OLD_PASSWORD), 401, "PASSWORD_WRONG");
    logIn(NEW_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC14_aNewPasswordMustFollowThePasswordRules() throws Exception {
    Cookie cookie = testLogin.signIn(user);
    Cookie otherBrowser = testLogin.signIn(user);

    assertRefused(changePassword(cookie, "too-short"), 422, "PASSWORD_TOO_SHORT");
    assertRefused(
        changePassword(cookie, LeakedPasswordStub.LEAKED_PASSWORD), 422, "PASSWORD_LEAKED");

    assertVisitor(otherBrowser, "USER");
    logIn(OLD_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC15_aNewPasswordCancelsAnEmailChangeAndAResetLink() throws Exception {
    askForLinks();

    changePassword(testLogin.signIn(user), NEW_PASSWORD).andExpect(status().isNoContent());

    assertThat(storedLinks()).isZero();
  }

  @Test
  void AC16_aDeletedAccountIsLoggedOutEverywhereAndKeepsItsData() throws Exception {
    AuthenticatorApp app = new AuthenticatorApp(totpService.startSetup(user, email).secret());
    totpService.confirmSetup(user, app.code());
    askForLinks();
    emailCodeService.createCode(user);
    Cookie thisBrowser = testLogin.signInWithCode(user);
    Cookie otherBrowser = testLogin.signInWithCode(user);
    changePhoneNumber(thisBrowser, "{\"phoneNumber\": \"402-555-0100\"}");

    deleteAccount(thisBrowser).andExpect(status().isNoContent());

    assertVisitor(thisBrowser, "GUEST");
    assertVisitor(otherBrowser, "GUEST");
    assertRefused(logIn(OLD_PASSWORD), 401, "PASSWORD_WRONG");
    assertThat(storedLinks()).isZero();
    assertThat(storedRows("email_code")).isZero();
    assertThat(storedRows("recovery_code")).isEqualTo(10);
    assertThat(jdbcTemplate.queryForMap("SELECT * FROM user_account WHERE id = ?", user.id()))
        .containsEntry("is_deleted", true)
        .containsEntry("email", email)
        .containsEntry("phone_number", "+1 402-555-0100");
  }

  @Test
  void AC16_theAddressIsToldAfterTheDeletion() throws Exception {
    deleteAccount(testLogin.signIn(user)).andExpect(status().isNoContent());

    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS)).send(any(), sent.capture());
    assertThat(sent.getValue().templateKey()).isEqualTo("account-deleted-notice");
    assertThat(sent.getValue().details().to()).containsExactly(email);
  }

  @Test
  void AC16_AC20_theDeletionStandsIfTheEmailFails(CapturedOutput log) throws Exception {
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("HTTP 500"));
    Cookie cookie = testLogin.signIn(user);

    deleteAccount(cookie).andExpect(status().isNoContent());

    await().untilAsserted(() -> assertThat(log).contains("A background email failed"));
    assertThat(log.getAll()).doesNotContain(email);
    assertVisitor(cookie, "GUEST");
    assertRefused(logIn(OLD_PASSWORD), 401, "PASSWORD_WRONG");
  }

  private void askForLinks() {
    oneUseLinkService.createEmailChangeLink(user.toString(), "new-" + email);
    oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, user.toString());
  }

  private void assertSensitiveChangesRefused(Cookie cookie, String code) throws Exception {
    assertRefused(changePassword(cookie, NEW_PASSWORD), 403, code);
    assertRefused(deleteAccount(cookie), 403, code);
    verifyNoInteractions(smtp2GoClient);
  }

  private ResultActions changePhoneNumber(Cookie cookie, String json) throws Exception {
    return putJson("/phone-number", cookie, json);
  }

  private ResultActions changeNightMode(Cookie cookie, boolean isOn) throws Exception {
    return putJson("/preferences", cookie, "{\"isDarkMode\": %s}".formatted(isOn));
  }

  private ResultActions changePassword(Cookie cookie, String password) throws Exception {
    return putJson("/password", cookie, "{\"newPassword\": \"%s\"}".formatted(password));
  }

  private ResultActions putJson(String path, Cookie cookie, String json) throws Exception {
    return mockMvc.perform(json(put(ACCOUNT + path), json).cookie(cookie).with(csrfToken()));
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String json) {
    return request.contentType(MediaType.APPLICATION_JSON).content(json);
  }

  private ResultActions deleteAccount(Cookie cookie) throws Exception {
    return mockMvc.perform(delete(ACCOUNT).cookie(cookie).with(csrfToken()));
  }

  private ResultActions logIn(String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/login").param("email", email).param("password", password).with(csrfToken()));
  }

  private void assertAccount(Cookie cookie, String field, Object value) throws Exception {
    mockMvc
        .perform(get(ACCOUNT).cookie(cookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$." + field).value(value));
  }

  private void assertVisitor(Cookie cookie, String visitor) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }

  private static void assertRefused(ResultActions response, int status, String code)
      throws Exception {
    response.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
  }

  private long storedLinks() {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM one_use_link WHERE holder = ?", Long.class, user.toString());
  }

  private long storedRows(String table) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM " + table + " WHERE account_name = ?", Long.class, user.toString());
  }
}
