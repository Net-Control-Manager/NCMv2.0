package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static com.ncm.app.service.email.LinkTokens.tokenIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.account.AdminAccountService;
import com.ncm.app.service.account.OneUseLinkService;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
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
import org.springframework.transaction.support.TransactionTemplate;

/**
 * In this package because {@link Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class AdminManagementServiceIntegrationTest extends IntegrationTest {

  private static final String ADMINS = "/api/v1/admin/admins";
  private static final String SEARCH = ADMINS + "/search";
  private static final String INVITATIONS = ADMINS + "/invitations";
  private static final String CONFIRM_EMAIL = ADMINS + "/email-change/confirm";
  private static final String SETUP = "/api/v1/admin-setup";
  private static final String PASSWORD = "admin-password-for-tests";
  private static final String NEW_PASSWORD = "new-password-for-tests";
  private static final String DETAILS =
      "{\"firstName\": \"Grace\", \"lastName\": \"Hopper\", \"phoneNumber\": \"(402) 555-0100\"}";

  private final String email = UUID.randomUUID() + "@example.com";
  private final String otherEmail = "other-" + email;

  private final MockMvc mockMvc;
  private final AdminAccountService adminAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final TotpService totpService;
  private final TestAdmins testAdmins;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName admin;
  private Cookie cookie;

  @Autowired
  AdminManagementServiceIntegrationTest(
      MockMvc mockMvc,
      AdminAccountService adminAccountService,
      OneUseLinkService oneUseLinkService,
      TotpService totpService,
      TestAdmins testAdmins,
      TestUsers testUsers,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.adminAccountService = adminAccountService;
    this.oneUseLinkService = oneUseLinkService;
    this.totpService = totpService;
    this.testAdmins = testAdmins;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.testEmailKeys = testEmailKeys;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  /** Other tests, and the start of the test app itself, add Admins too. */
  @BeforeEach
  void logInAsTheOnlyAdmin() throws Exception {
    jdbcTemplate.update("UPDATE admin_account SET is_owner = false, is_deleted = true");
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    admin = testAdmins.add(email, PASSWORD);
    turnOnTotp(admin, email);
    cookie = testLogin.signInWithCode(admin);
  }

  @Test
  void AC6_anAdminSeesAllAdminsAndWhoHasNotCompletedTheSetup() throws Exception {
    invite(otherEmail).andExpect(status().isAccepted());

    listAdmins(cookie)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.content[?(@.email == '%s')].isSetupComplete", email).value(true))
        .andExpect(
            jsonPath("$.content[?(@.email == '%s')].isSetupComplete", otherEmail).value(false));
  }

  @Test
  void A27_AC2_adminsAreFoundByAPartOfTheAddressOrTheNameIgnoringCase() throws Exception {
    AccountName other = addAdmin(otherEmail);
    change(other, DETAILS).andExpect(status().isOk());

    assertFound(search("", " OTHER-" + email), otherEmail);
    assertFound(search("", "grace HOP"), otherEmail);
    assertFound(search("", "nobody"));
    assertFound(search("", "%"));
    assertFound(search("?sort=email", email), email, otherEmail);
  }

  @Test
  void A27_AC2_adminsAreFilteredByTheirSetup() throws Exception {
    addInvitedAdmin();

    assertFound(send(post(SEARCH), "{\"text\": \"\", \"isSetupComplete\": true}", cookie), email);
    assertFound(
        send(post(SEARCH), "{\"text\": \"\", \"isSetupComplete\": false}", cookie), otherEmail);
  }

  @Test
  void A27_AC2_theServerSortsAndPagesTheAdmins() throws Exception {
    AccountName other = addAdmin(otherEmail);
    change(admin, DETAILS);
    change(other, DETAILS.replace("Hopper", "Adams").replace("Grace", "Zoe"));

    assertFound(search("?sort=lastName,asc", ""), otherEmail, email);
    assertFound(search("?sort=lastName,desc", ""), email, otherEmail);
    assertFound(search("?sort=firstName,asc", ""), email, otherEmail);
    assertFound(search("?sort=lastName,asc&size=1&page=1", ""), email)
        .andExpect(jsonPath("$.page.totalElements").value(2));
  }

  /** The order of the hashes would tell something about them. */
  @Test
  void A27_AC2_onlyFieldsOnTheListCanSortTheAdmins() throws Exception {
    assertRefused(search("?sort=passwordHash", ""), "SORT_UNKNOWN");
    assertRefused(search("?sort=password_hash", ""), "SORT_UNKNOWN");
  }

  @Test
  void AC6_anInvitedAdminChoosesAPasswordAndCompletesTheSetupWithoutAnotherOne() throws Exception {
    invite(otherEmail.toUpperCase()).andExpect(status().isAccepted());

    ResultActions accepted = accept(lastTokenTo(otherEmail), NEW_PASSWORD);

    accepted.andExpect(status().isNoContent());
    Cookie invited = sessionCookie(accepted);
    assertSession(invited, "ADMIN", "ADMIN_SETUP");
    listAdmins(invited).andExpect(status().isForbidden());
    ResultActions completed = completeSetup(invited, startSetup(invited, false));
    completed.andExpect(status().isOk()).andExpect(jsonPath("$.codes.length()").value(10));
    listAdmins(sessionCookie(completed)).andExpect(status().isOk());
    assertSession(sessionCookie(logIn(otherEmail, NEW_PASSWORD)), "ADMIN", "SECOND_FACTOR");
  }

  @Test
  void AC2_theFirstAdminCanNotKeepTheInitialPassword() throws Exception {
    Cookie firstAdmin = testLogin.signIn(testAdmins.add(otherEmail, PASSWORD));

    assertRefused(completeSetup(firstAdmin, startSetup(firstAdmin, true)), "PASSWORD_REQUIRED");

    assertSession(firstAdmin, "ADMIN", "ADMIN_SETUP");
  }

  @Test
  void AC6_anInvitedAdminCanNotLogInBeforeOpeningTheLink() throws Exception {
    invite(otherEmail).andExpect(status().isAccepted());

    logIn(otherEmail, "").andExpect(status().isUnauthorized());
    logIn(otherEmail, PASSWORD)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("PASSWORD_WRONG"));
  }

  @Test
  void AC6_theInvitationWorksOnceFor24Hours() throws Exception {
    invite(otherEmail);
    String token = lastTokenTo(otherEmail);
    accept(token, NEW_PASSWORD).andExpect(status().isNoContent());
    assertRefused(accept(token, PASSWORD), "LINK_INVALID");

    invite(otherEmail);
    jdbcTemplate.update(
        "UPDATE one_use_link SET expires_at = expires_at - interval '24 hours'"
            + " WHERE purpose = 'ADMIN_INVITATION'");
    assertRefused(accept(lastTokenTo(otherEmail), PASSWORD), "LINK_INVALID");
  }

  @Test
  void AC6_aRefusedPasswordDoesNotUseUpTheInvitation() throws Exception {
    invite(otherEmail);
    String token = lastTokenTo(otherEmail);

    assertRefused(accept(token, "too-short"), "PASSWORD_TOO_SHORT");
    assertRefused(accept(token, LeakedPasswordStub.LEAKED_PASSWORD), "PASSWORD_LEAKED");

    accept(token, NEW_PASSWORD).andExpect(status().isNoContent());
  }

  /** So an Admin who closed the page and forgot the password can start again. */
  @Test
  void AC6_aNewInvitationCancelsTheOldOneAndReplacesThePassword() throws Exception {
    invite(otherEmail);
    String oldToken = lastTokenTo(otherEmail);
    invite(otherEmail).andExpect(status().isAccepted());
    String token = lastTokenTo(otherEmail);
    assertRefused(accept(oldToken, PASSWORD), "LINK_INVALID");
    Cookie earlier = sessionCookie(accept(token, PASSWORD));

    invite(otherEmail).andExpect(status().isAccepted());
    accept(lastTokenTo(otherEmail), NEW_PASSWORD).andExpect(status().isNoContent());

    assertSession(earlier, "GUEST", "NONE");
    logIn(otherEmail, PASSWORD).andExpect(status().isUnauthorized());
    logIn(otherEmail, NEW_PASSWORD).andExpect(status().isNoContent());
    assertThat(accountsWith(otherEmail)).isEqualTo(1);
  }

  /** Otherwise the mailbox would be enough to replace the password of a finished account. */
  @Test
  void AC6_anInvitationNeverWorksForAnAdminWithACompletedSetup() throws Exception {
    assertRefused(invite(email), "EMAIL_IN_USE");
    String token =
        tokenIn(
            oneUseLinkService.createLink(LinkPurpose.ADMIN_INVITATION, admin.toString()).value());

    assertRefused(accept(token, NEW_PASSWORD), "LINK_INVALID");

    logIn(email, PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC3_aUsersAddressCanBeInvited() throws Exception {
    testUsers.add(otherEmail, PASSWORD);

    invite(otherEmail).andExpect(status().isAccepted());
  }

  @Test
  void AC20_anInvitationThatCouldNotBeSentCanBeSentAgain() throws Exception {
    when(smtp2GoClient.send(any(), any()))
        .thenThrow(new EmailRefusedException("HTTP 500"))
        .thenReturn("smtp2go-2");

    invite(otherEmail)
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.code").value("EMAIL_NOT_SENT"));
    invite(otherEmail).andExpect(status().isAccepted());

    accept(lastTokenTo(otherEmail), NEW_PASSWORD).andExpect(status().isNoContent());
  }

  @Test
  void AC6_anAdminChangesTheNameAndPhoneNumberOfAnAdmin() throws Exception {
    change(admin, DETAILS)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.firstName").value("Grace"))
        .andExpect(jsonPath("$.lastName").value("Hopper"))
        .andExpect(jsonPath("$.phoneNumber").value("+1 402-555-0100"));

    change(admin, "{\"firstName\": \"Grace\", \"lastName\": \"Hopper\"}")
        .andExpect(jsonPath("$.phoneNumber").isEmpty());
  }

  @Test
  void AC6_aNewEmailWorksOnlyAfterThatAdminConfirmsIt() throws Exception {
    requestEmailChange(admin, otherEmail).andExpect(status().isAccepted());
    String token = lastTokenTo(otherEmail);
    assertThat(lastTextTo(email)).contains("https://ncm.example.com/admin/password-reset");
    logIn(email, PASSWORD).andExpect(status().isNoContent());

    confirmEmail(token, cookie).andExpect(status().isNoContent());

    logIn(email, PASSWORD).andExpect(status().isUnauthorized());
    logIn(otherEmail, PASSWORD).andExpect(status().isNoContent());
    assertRefused(confirmEmail(token, cookie), "LINK_INVALID");
  }

  /** A stranger who got the link because of a typing mistake can do nothing with it. */
  @Test
  void AC6_onlyTheAdminWhoseAddressChangesCanConfirmIt() throws Exception {
    Cookie otherAdmin = testLogin.signInWithCode(addAdmin(otherEmail));
    requestEmailChange(admin, "typo-" + email);
    String token = lastTokenTo("typo-" + email);

    confirmEmail(token).andExpect(status().isUnauthorized());
    confirmEmail(token, testLogin.signIn(admin)).andExpect(status().isForbidden());
    assertRefused(confirmEmail(token, otherAdmin), "LINK_INVALID");

    logIn(email, PASSWORD).andExpect(status().isNoContent());
    confirmEmail(token, cookie).andExpect(status().isNoContent());
  }

  @Test
  void AC6_anEmailChangeNeedsAFreeAddressWhenAskedForAndWhenConfirmed() throws Exception {
    assertRefused(requestEmailChange(admin, email.toUpperCase()), "EMAIL_IN_USE");
    requestEmailChange(admin, otherEmail).andExpect(status().isAccepted());
    AccountName other = addAdmin(otherEmail);
    assertRefused(requestEmailChange(admin, otherEmail), "EMAIL_IN_USE");
    String token = lastTokenTo(otherEmail);
    assertRefused(confirmEmail(token, cookie), "EMAIL_IN_USE");

    remove(other).andExpect(status().isNoContent());
    confirmEmail(token, cookie).andExpect(status().isNoContent());
  }

  @Test
  void AC6_theAddressOfAnInvitedAdminIsChangedByInvitingAgain() throws Exception {
    AccountName invited = addInvitedAdmin();

    assertRefused(requestEmailChange(invited, "new-" + email), "ADMIN_SETUP_OPEN");
  }

  @Test
  void AC6_withoutTheNoticeToTheOldAddressThereIsNoEmailChange() throws Exception {
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("HTTP 500"));

    requestEmailChange(admin, otherEmail).andExpect(status().isBadGateway());

    assertThat(storedLinks(admin)).isZero();
  }

  @Test
  void AC6_aPasswordResetCancelsARequestedEmailChange() throws Exception {
    requestEmailChange(admin, otherEmail);
    String reset =
        tokenIn(oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, admin.toString()).value());

    send(post("/api/v1/password-reset/complete"), tokenAndPassword(reset, NEW_PASSWORD))
        .andExpect(status().isOk());

    assertThat(storedLinks(admin)).isZero();
  }

  @Test
  void AC6_aRemovedAdminIsLoggedOutAndCanNotLogInOrResetThePassword() throws Exception {
    AccountName other = addAdmin(otherEmail);
    Cookie otherCookie = testLogin.signInWithCode(other);
    oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, other.toString());

    remove(other).andExpect(status().isNoContent());

    assertSession(otherCookie, "GUEST", "NONE");
    logIn(otherEmail, PASSWORD)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("PASSWORD_WRONG"));
    assertThat(storedLinks(other)).isZero();
    assertThat(adminAccountService.findAdminWithCompletedSetup(otherEmail)).isEmpty();
    listAdmins(cookie).andExpect(jsonPath("$.content.length()").value(1));
    remove(other).andExpect(status().isNotFound());
    change(other, DETAILS).andExpect(status().isNotFound());
    assertThat(accountsWith(otherEmail)).isEqualTo(1);
  }

  /** A login at the moment of the removal could leave a session behind. */
  @Test
  void AC6_aSessionThatOutlivesTheRemovalOpensNothing() throws Exception {
    AccountName other = addAdmin(otherEmail);
    removeAsAdmin(other);
    Cookie left = testLogin.signInWithCode(other);

    listAdmins(left).andExpect(status().isForbidden());
    invite("new-" + email, left).andExpect(status().isForbidden());
  }

  @Test
  void AC6_removingAnInvitedAdminCancelsTheInvitation() throws Exception {
    AccountName invited = addInvitedAdmin();
    invite(otherEmail);

    remove(invited).andExpect(status().isNoContent());

    assertRefused(accept(lastTokenTo(otherEmail), NEW_PASSWORD), "LINK_INVALID");
    String lateLink =
        oneUseLinkService.createLink(LinkPurpose.ADMIN_INVITATION, invited.toString()).value();
    assertRefused(accept(tokenIn(lateLink), NEW_PASSWORD), "LINK_INVALID");
  }

  @Test
  void AC6_aRemovedAdminsAddressGetsANewAccount() throws Exception {
    AccountName removed = addAdmin(otherEmail);
    remove(removed);

    invite(otherEmail).andExpect(status().isAccepted());
    ResultActions accepted = accept(lastTokenTo(otherEmail), NEW_PASSWORD);

    assertSession(sessionCookie(accepted), "ADMIN", "ADMIN_SETUP");
    logIn(otherEmail, PASSWORD).andExpect(status().isUnauthorized());
    assertThat(accountsWith(otherEmail)).isEqualTo(2);
    String oldReset =
        oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, removed.toString()).value();
    assertRefused(
        send(
            post("/api/v1/password-reset/complete"), tokenAndPassword(tokenIn(oldReset), PASSWORD)),
        "LINK_INVALID");
  }

  @Test
  void AC6_theLastActiveAdminCanNotBeRemovedAndAnOpenSetupDoesNotCount() throws Exception {
    AccountName invited = addInvitedAdmin();

    assertRefused(remove(admin), "LAST_ACTIVE_ADMIN");
    listAdmins(cookie).andExpect(status().isOk());

    remove(invited).andExpect(status().isNoContent());
    addAdmin("another-" + email);
    remove(admin).andExpect(status().isNoContent());
    assertSession(cookie, "GUEST", "NONE");
  }

  /** The second removal starts before the first one commits, and must wait for it. */
  @Test
  void AC6_twoAdminsCanNotRemoveEachOtherAtTheSameTime() throws Exception {
    AccountName other = addAdmin(otherEmail);
    try (ExecutorService browser = Executors.newSingleThreadExecutor()) {
      Future<ResultActions> second =
          transactionTemplate.execute(status -> {
            removeAsAdmin(other);
            Future<ResultActions> request = browser.submit(() -> remove(admin));
            await().until(this::isSomeoneWaitingForALock);
            return request;
          });

      assertRefused(second.get(), "LAST_ACTIVE_ADMIN");
    }
  }

  @Test
  void AC26_everyChangeToAnAdminIsRecordedWithTheAdminWhoDidIt() throws Exception {
    AccountName other = addAdmin(otherEmail);

    change(other, DETAILS).andExpect(status().isOk());
    requestEmailChange(other, "new-" + email).andExpect(status().isAccepted());
    confirmEmail(lastTokenTo("new-" + email), testLogin.signInWithCode(other))
        .andExpect(status().isNoContent());
    remove(other).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(other.id()))
        .containsExactly(
            by(admin, "ADMIN_DETAILS_CHANGED"),
            by(admin, "ADMIN_EMAIL_CHANGE_REQUESTED"),
            by(other, "ADMIN_EMAIL_CHANGED"),
            by(admin, "ADMIN_REMOVED"));
  }

  /** The invitation is accepted in a browser where the inviting Admin is still logged in. */
  @Test
  void AC26_anInvitedAdminIsRecordedAsTheOneWhoAcceptsAndCompletesTheSetup() throws Exception {
    invite(otherEmail).andExpect(status().isAccepted());
    Cookie invitedCookie =
        sessionCookie(
            send(
                post("/api/v1/admin-invitation/accept"),
                tokenAndPassword(lastTokenTo(otherEmail), NEW_PASSWORD),
                cookie));
    AuthenticatorApp app = startSetup(invitedCookie, false);
    assertRefused(completeSetup(invitedCookie, new AuthenticatorApp("AAAAAAAA")), "CODE_WRONG");
    completeSetup(invitedCookie, app).andExpect(status().isOk());

    AccountName invited = adminAccountService.findAdminWithCompletedSetup(otherEmail).orElseThrow();
    assertThat(testAdminActions.on(invited.id()))
        .containsExactly(
            by(admin, "ADMIN_INVITED"),
            by(invited, "ADMIN_INVITATION_ACCEPTED"),
            by(invited, "ADMIN_SETUP_COMPLETED"));
  }

  @Test
  void AC26_aPasswordResetIsRecordedAsTheAdminsOwnAction() throws Exception {
    String link =
        oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, admin.toString()).value();

    send(post("/api/v1/password-reset/complete"), tokenAndPassword(tokenIn(link), NEW_PASSWORD))
        .andExpect(status().isOk());

    assertThat(testAdminActions.on(admin.id())).containsExactly(by(admin, "ADMIN_PASSWORD_RESET"));
  }

  @Test
  void AC26_aRefusedChangeToAnAdminLeavesNoRecord() throws Exception {
    assertRefused(remove(admin), "LAST_ACTIVE_ADMIN");
    assertRefused(invite(email), "EMAIL_IN_USE");
    assertRefused(requestEmailChange(admin, email), "EMAIL_IN_USE");
    assertRefused(confirmEmail("unknown", cookie), "LINK_INVALID");

    assertThat(testAdminActions.on(admin.id())).isEmpty();
  }

  @Test
  void AC17_everyChangeNeedsACodeFromTheLast10Minutes() throws Exception {
    Cookie old = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));

    listAdmins(old).andExpect(status().isOk());
    assertRecentCodeNeeded(send(post(INVITATIONS), emailJson("email", otherEmail), old));
    assertRecentCodeNeeded(send(put(ADMINS + "/" + admin.id()), DETAILS, old));
    assertRecentCodeNeeded(
        send(
            post(ADMINS + "/" + admin.id() + "/email-change"),
            emailJson("newEmail", otherEmail),
            old));
    assertRecentCodeNeeded(send(delete(ADMINS + "/" + admin.id()), "", old));
    verify(smtp2GoClient, never()).send(any(), any());
  }

  @Test
  void AC7_guestsAndUsersCanDoNothingWithAdmins() throws Exception {
    Cookie user = testLogin.signInWithCode(testUsers.add(otherEmail, PASSWORD));

    listAdmins().andExpect(status().isUnauthorized());
    listAdmins(user).andExpect(status().isForbidden());
    invite(otherEmail, user).andExpect(status().isForbidden());
    send(delete(ADMINS + "/" + admin.id()), "", user).andExpect(status().isForbidden());
  }

  @Test
  void noPersonalDataIsLogged(CapturedOutput log) throws Exception {
    invite(otherEmail);
    assertRefused(invite(email), "EMAIL_IN_USE");
    requestEmailChange(admin, "new-" + email);
    confirmEmail(lastTokenTo("new-" + email), cookie);
    change(admin, DETAILS);
    search("", email);

    assertThat(log.getAll()).doesNotContain(email).doesNotContain("Hopper", "555 123");
  }

  private AccountName addInvitedAdmin() {
    return TestLogin.callAs(admin, () -> adminAccountService.addInvitedAdmin(otherEmail));
  }

  /** Straight in the service, so the removed Admin's sessions aren't ended. */
  private void removeAsAdmin(AccountName other) {
    TestLogin.callAs(
        admin,
        () -> {
          adminAccountService.removeAdmin(other);
          return other;
        });
  }

  private AccountName addAdmin(String address) {
    AccountName added = testAdmins.add(address, PASSWORD);
    turnOnTotp(added, address);
    return added;
  }

  private void turnOnTotp(AccountName account, String address) {
    String secret = totpService.startSetup(account, address).secret();
    totpService.confirmSetup(account, new AuthenticatorApp(secret).code());
  }

  private ResultActions listAdmins(Cookie... as) throws Exception {
    return send(post(SEARCH), "{\"text\": \"\"}", as);
  }

  private ResultActions search(String query, String text) throws Exception {
    return send(post(SEARCH + query), emailJson("text", text), cookie);
  }

  private static ResultActions assertFound(ResultActions response, String... emails)
      throws Exception {
    return response
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].email", equalTo(List.of(emails))));
  }

  private ResultActions invite(String address) throws Exception {
    return invite(address, cookie);
  }

  private ResultActions invite(String address, Cookie as) throws Exception {
    return send(post(INVITATIONS), emailJson("email", address), as);
  }

  private ResultActions accept(String token, String password) throws Exception {
    return send(post("/api/v1/admin-invitation/accept"), tokenAndPassword(token, password));
  }

  private ResultActions change(AccountName account, String json) throws Exception {
    return send(put(ADMINS + "/" + account.id()), json, cookie);
  }

  private ResultActions remove(AccountName account) throws Exception {
    return send(delete(ADMINS + "/" + account.id()), "", cookie);
  }

  private ResultActions requestEmailChange(AccountName account, String address) throws Exception {
    return send(
        post(ADMINS + "/" + account.id() + "/email-change"),
        emailJson("newEmail", address),
        cookie);
  }

  private ResultActions confirmEmail(String token, Cookie... cookies) throws Exception {
    return send(post(CONFIRM_EMAIL), "{\"token\": \"%s\"}".formatted(token), cookies);
  }

  private AuthenticatorApp startSetup(Cookie as, boolean needsNewPassword) throws Exception {
    String body =
        send(post(SETUP + "/totp"), "", as)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.needsNewPassword").value(needsNewPassword))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return new AuthenticatorApp(JsonPath.read(body, "$.secret"));
  }

  private ResultActions completeSetup(Cookie as, AuthenticatorApp newApp) throws Exception {
    String json = "{\"firstName\": \"Ada\", \"lastName\": \"Lovelace\", \"code\": \"%s\"}";
    return send(post(SETUP + "/complete"), json.formatted(newApp.code()), as);
  }

  private ResultActions logIn(String address, String password) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/login")
            .param("email", address)
            .param("password", password)
            .with(csrfToken()));
  }

  private ResultActions send(MockHttpServletRequestBuilder request, String json, Cookie... cookies)
      throws Exception {
    request.contentType(MediaType.APPLICATION_JSON).content(json).with(csrfToken());
    return mockMvc.perform(cookies.length == 0 ? request : request.cookie(cookies));
  }

  private static String emailJson(String field, String address) {
    return "{\"%s\": \"%s\"}".formatted(field, address);
  }

  private static String tokenAndPassword(String token, String password) {
    return "{\"token\": \"%s\", \"password\": \"%s\"}".formatted(token, password);
  }

  private static void assertRefused(ResultActions response, String code) throws Exception {
    response.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value(code));
  }

  private static void assertRecentCodeNeeded(ResultActions response) throws Exception {
    response
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));
  }

  private void assertSession(Cookie sessionCookie, String visitor, String owedStep)
      throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(sessionCookie))
        .andExpect(jsonPath("$.visitor").value(visitor))
        .andExpect(jsonPath("$.owedStep").value(owedStep));
  }

  private static Cookie sessionCookie(ResultActions response) {
    return response.andReturn().getResponse().getCookie(TestLogin.SESSION_COOKIE);
  }

  private String lastTokenTo(String address) {
    return tokenIn(lastTextTo(address));
  }

  private String lastTextTo(String address) {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, atLeastOnce()).send(any(), sent.capture());
    return sent.getAllValues().stream()
        .filter(outgoing -> outgoing.details().to().contains(address))
        .reduce((earlier, later) -> later)
        .orElseThrow()
        .body()
        .textBody();
  }

  private boolean isSomeoneWaitingForALock() {
    return jdbcTemplate.queryForObject(
            "SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock'", Long.class)
        > 0;
  }

  private long accountsWith(String address) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM admin_account WHERE email = ?", Long.class, address);
  }

  private long storedLinks(AccountName account) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM one_use_link WHERE holder = ?", Long.class, account.toString());
  }
}
