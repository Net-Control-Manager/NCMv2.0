package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.WaitingRequests;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.UserAccountService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * A manager deletes a Group (spec A3.3 AC7). In this package because {@link Smtp2GoClient}, which
 * no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class GroupDeletionServiceIntegrationTest extends IntegrationTest {

  private static final String GROUP_NAME = "Secret Club";
  private static final int SEND_TIMEOUT_MILLIS = 10_000;
  private static final Duration LONG_AGO = Duration.ofMinutes(11);

  private final MockMvc mockMvc;
  private final UserAccountService userAccountService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final WaitingRequests waitingRequests;
  private final JdbcTemplate jdbcTemplate;
  private final ThreadPoolTaskExecutor applicationTaskExecutor;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName manager;
  private AccountName other;
  private Cookie login;
  private UUID groupId;

  @Autowired
  GroupDeletionServiceIntegrationTest(
      MockMvc mockMvc,
      UserAccountService userAccountService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      WaitingRequests waitingRequests,
      JdbcTemplate jdbcTemplate,
      ThreadPoolTaskExecutor applicationTaskExecutor) {
    this.mockMvc = mockMvc;
    this.userAccountService = userAccountService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.testEmailKeys = testEmailKeys;
    this.waitingRequests = waitingRequests;
    this.jdbcTemplate = jdbcTemplate;
    this.applicationTaskExecutor = applicationTaskExecutor;
  }

  @BeforeEach
  void addGroupAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    manager = addUser();
    other = addUser();
    login = testLogin.signIn(manager);
    groupId = addGroup(manager, other);
  }

  /** Waits for the emails, or the next test would count them as its own. */
  @AfterEach
  void deleteGroups() {
    awaitEmails();
    testGroups.deleteAll();
  }

  @Test
  void AC7_theGroupDisappearsForEveryManagerAndNothingIsErased() throws Exception {
    deleteGroup(login).andExpect(status().isNoContent());

    for (Cookie cookie : List.of(login, testLogin.signIn(other))) {
      mockMvc
          .perform(get("/api/v1/groups").cookie(cookie))
          .andExpect(jsonPath("$.length()").value(0));
      mockMvc.perform(get(path()).cookie(cookie)).andExpect(status().isNotFound());
    }
    deleteGroup(login).andExpect(status().isNotFound());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM ncm_group JOIN group_manager ON group_id = ncm_group.id",
                Integer.class))
        .isEqualTo(2);
  }

  @Test
  void AC7_itsInvitationsEndAndDoNotComeBackWithTheGroup() throws Exception {
    AccountName invited = addUser();
    jdbcTemplate.update(
        """
        INSERT INTO group_manager_invitation (id, group_id, email, expires_at)
        VALUES (gen_random_uuid(), ?, ?, now() + interval '7 days')
        """,
        groupId,
        userAccountService.getEmail(invited));
    String invitation =
        jdbcTemplate.queryForObject("SELECT id FROM group_manager_invitation", String.class);

    deleteGroup(login).andExpect(status().isNoContent());
    jdbcTemplate.update("UPDATE ncm_group SET is_deleted = false");

    mockMvc
        .perform(
            post("/api/v1/account/group-invitations/" + invitation + "/accept")
                .cookie(testLogin.signIn(invited))
                .with(csrfToken()))
        .andExpect(status().isNotFound());
  }

  /** The email doesn't have the name of the Group, like the other emails about Groups (A3.2 §6). */
  @Test
  void AC7_onlyTheOtherActiveManagersGetAnEmail() throws Exception {
    AccountName third = addUser();
    AccountName suspended = addUser();
    AccountName deleted = addUser();
    List.of(third, suspended, deleted).forEach(user -> testGroups.addManager(groupId, user));
    testUsers.suspend(suspended);
    testUsers.delete(deleted);

    deleteGroup(login).andExpect(status().isNoContent());

    assertThat(sentEmails(2))
        .allMatch(email -> email.templateKey().equals("group-deleted-notice"))
        .allMatch(email -> !textOf(email).contains(GROUP_NAME))
        .allMatch(email -> textOf(email).contains("https://ncm.example.com/groups"))
        .extracting(email -> email.details().to().getFirst())
        .containsExactlyInAnyOrder(
            userAccountService.getEmail(other), userAccountService.getEmail(third));
  }

  @Test
  void AC7_itNeedsARecentLogin() throws Exception {
    deleteGroup(testLogin.signInWithOldPassword(manager, LONG_AGO))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("RECENT_PASSWORD_REQUIRED"));

    userAccountService.turnOnEmailCodes(manager);
    deleteGroup(login)
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("SECOND_FACTOR_REQUIRED"));
    deleteGroup(testLogin.signInWithOldCode(manager, LONG_AGO))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));

    assertThat(isDeleted()).isFalse();
    deleteGroup(testLogin.signInWithCode(manager)).andExpect(status().isNoContent());
  }

  @Test
  void AC7_anAdminWhoActsAsTheUserIsRefused() throws Exception {
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");

    deleteGroup(testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("IMPERSONATION_REFUSED"));

    assertThat(isDeleted()).isFalse();
    sentEmails(0);
  }

  @Test
  void AC7_twoWhoDeleteItAtOnceDeleteItOnce() throws Exception {
    Cookie loginOfOther = testLogin.signIn(other);

    List<Integer> answers =
        waitingRequests.sendAtOnce(() -> deleteGroup(login), () -> deleteGroup(loginOfOther));

    assertThat(answers).containsExactlyInAnyOrder(204, 404);
    sentEmails(1);
  }

  @Test
  void AC7_aFailedEmailUndoesNothingAndDoesNotStopTheNextOne(CapturedOutput log) throws Exception {
    AccountName third = addUser();
    testGroups.addManager(groupId, third);
    String addressOfOther = userAccountService.getEmail(other);
    when(smtp2GoClient.send(
            any(),
            argThat(email -> email != null && email.details().to().contains(addressOfOther))))
        .thenThrow(new IllegalStateException("made up"));

    deleteGroup(login).andExpect(status().isNoContent());

    assertThat(sentEmails(2))
        .extracting(email -> email.details().to().getFirst())
        .contains(userAccountService.getEmail(third));
    assertThat(isDeleted()).isTrue();
    assertThat(log).contains("A background email failed").doesNotContain(addressOfOther);
  }

  /** Someone could add a User to many Groups and then delete them all. */
  @Test
  void AC7_aUserGetsAtMostTenSuchEmailsInAnHour() throws Exception {
    for (int i = 0; i < 12; i++) {
      groupId = addGroup(manager, other);
      deleteGroup(login).andExpect(status().isNoContent());
      awaitEmails();
    }

    sentEmails(10);
  }

  @Test
  void AC7_aDeletionIsInTheActivityLogWithIdsOnly(CapturedOutput log) throws Exception {
    deleteGroup(login).andExpect(status().isNoContent());

    assertThat(log)
        .contains("Group " + groupId + " deleted by User " + manager.id())
        .doesNotContain(GROUP_NAME);
  }

  private ResultActions deleteGroup(Cookie cookie) throws Exception {
    return mockMvc.perform(delete(path()).cookie(cookie).with(csrfToken()));
  }

  private String path() {
    return "/api/v1/groups/" + groupId;
  }

  private void awaitEmails() {
    await()
        .until(() ->
            applicationTaskExecutor.getActiveCount() == 0
                && applicationTaskExecutor.getQueueSize() == 0);
  }

  /** All that were tried. Fails if it is another number, also if one more comes later. */
  private List<OutgoingEmail> sentEmails(int number) {
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS).times(number)).send(any(), any());
    awaitEmails();
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, times(number)).send(any(), sent.capture());
    return sent.getAllValues();
  }

  private static String textOf(OutgoingEmail email) {
    return email.body().subject() + email.body().htmlBody() + email.body().textBody();
  }

  private boolean isDeleted() {
    return jdbcTemplate.queryForObject(
        "SELECT is_deleted FROM ncm_group WHERE id = ?", Boolean.class, groupId);
  }

  private UUID addGroup(AccountName... managers) {
    UUID id = testGroups.add(GROUP_NAME);
    for (AccountName user : managers) {
      testGroups.addManager(id, user);
    }
    return id;
  }

  private AccountName addUser() {
    return testUsers.add(newAddress(), "password-for-tests");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
