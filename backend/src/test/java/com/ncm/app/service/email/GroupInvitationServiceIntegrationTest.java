package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.group.GroupManagerRecordService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * How a Group gets further managers (spec A3.2 AC9 to AC12). In this package because {@link
 * Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class GroupInvitationServiceIntegrationTest extends IntegrationTest {

  private static final String INVITATIONS = "/api/v1/account/group-invitations";
  private static final String GROUP_NAME = "Secret Club";
  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final String invited = newAddress();

  private final MockMvc mockMvc;
  private final GroupManagerRecordService groupManagerRecordService;
  private final UserAccountService userAccountService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private final ThreadPoolTaskExecutor applicationTaskExecutor;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName manager;
  private Cookie login;
  private UUID groupId;

  @Autowired
  GroupInvitationServiceIntegrationTest(
      MockMvc mockMvc,
      GroupManagerRecordService groupManagerRecordService,
      UserAccountService userAccountService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate,
      ThreadPoolTaskExecutor applicationTaskExecutor) {
    this.mockMvc = mockMvc;
    this.groupManagerRecordService = groupManagerRecordService;
    this.userAccountService = userAccountService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.testEmailKeys = testEmailKeys;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
    this.applicationTaskExecutor = applicationTaskExecutor;
  }

  @BeforeEach
  void addGroupAndAcceptEmails() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    manager = addUser(newAddress());
    login = testLogin.signIn(manager);
    groupId = addGroup(manager);
  }

  /** Waits for the emails, or the next test would count them as its own. */
  @AfterEach
  void deleteEverything() {
    await()
        .until(() ->
            applicationTaskExecutor.getActiveCount() == 0
                && applicationTaskExecutor.getQueueSize() == 0);
    testGroups.deleteAll();
    testStations.deleteAll();
  }

  @Test
  void AC9_aClaimedCallsignMakesItsUserAManagerAtOnceAndTellsThem() throws Exception {
    AccountName ham = addUserWithStation("W1ABC", LicenseType.AMATEUR);
    AccountName gmrs = addUserWithStation("WABC123", LicenseType.GMRS);

    inviteCallsign(" w1abc ").andExpect(status().isNoContent()).andExpect(content().string(""));
    inviteCallsign("WABC123").andExpect(status().isNoContent());

    assertThat(managers()).containsExactlyInAnyOrder(manager.id(), ham.id(), gmrs.id());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT added_by_user_id FROM group_manager WHERE user_id = ?",
                UUID.class,
                ham.id()))
        .isEqualTo(manager.id());
    assertThat(sentEmails(2))
        .allMatch(email -> email.templateKey().equals("group-manager-notice"))
        .extracting(email -> email.details().to().getFirst())
        .containsExactlyInAnyOrder(
            userAccountService.getEmail(ham), userAccountService.getEmail(gmrs));
  }

  @Test
  void AC9_ifNobodyHasClaimedTheCallsignNothingIsSavedAndEmailIsSuggested() throws Exception {
    testStations.add("W1AAA");
    AccountName suspended = addUserWithStation("W1BBB", LicenseType.AMATEUR);
    testUsers.suspend(suspended);
    addUserWithStation("W1CCC", LicenseType.AMATEUR);
    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE callsign = 'W1CCC'");

    for (String callsign : List.of("W1AAA", "W1BBB", "W1CCC", "W1DDD", "no callsign")) {
      inviteCallsign(callsign)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("CALLSIGN_NOT_CLAIMED"))
          .andExpect(
              jsonPath("$.detail")
                  .value(
                      "No User has claimed this callsign. Try adding the person by email"
                          + " address."));
    }

    assertThat(managers()).containsExactly(manager.id());
    verifyNoInteractions(smtp2GoClient);
  }

  @Test
  void AC9_whoManagesTheGroupAlreadyIsNotAddedAgain() throws Exception {
    addUserWithStation("W1ABC", LicenseType.AMATEUR);
    inviteCallsign("W1ABC").andExpect(status().isNoContent());

    inviteCallsign("W1ABC")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ALREADY_MANAGER"));

    assertThat(managers()).hasSize(2);
    assertThat(sentEmails(1)).hasSize(1);
  }

  @Test
  void AC9_theSameCallsignTwiceAtOnceIsAddedOnce() {
    jdbcTemplate.update("DELETE FROM email_limit");
    addUserWithStation("W1ABC", LicenseType.AMATEUR);

    List<Integer> answers = atOnce(() -> inviteCallsign("W1ABC"), () -> inviteCallsign("W1ABC"));

    assertThat(answers).containsExactlyInAnyOrder(204, 409);
    assertThat(managers()).hasSize(2);
    assertThat(countedEmails()).as("one each for who sends it and who gets it").isEqualTo(2);
  }

  /** The Group is deleted after the check of the limits and before anything is saved. */
  @Test
  void AC12_whatIsRefusedAfterItWasCountedDoesNotCount() {
    jdbcTemplate.update("DELETE FROM email_limit");
    addUserWithStation("W1ABC", LicenseType.AMATEUR);

    List<Integer> answers =
        whileWaitingForTheGroup(
            () -> testGroups.markDeleted(groupId),
            () -> inviteCallsign("W1ABC"),
            () -> inviteEmail(invited));

    assertThat(answers).containsExactly(404, 404);
    assertThat(countedEmails()).isZero();
    verifyNoInteractions(smtp2GoClient);
  }

  /** With an account, without one, and with one that manages the Group already. */
  @Test
  void AC10_everyAddressGetsTheSameAnswerAndTheSameEmail() throws Exception {
    String withAccount = newAddress();
    addUser(withAccount);
    String ofManager = userAccountService.getEmail(manager);

    for (String address : List.of(invited, withAccount, ofManager)) {
      inviteEmail(address).andExpect(status().isNoContent()).andExpect(content().string(""));
    }

    assertThat(invitedAddresses()).containsExactlyInAnyOrder(invited, withAccount, ofManager);
    List<OutgoingEmail> emails = sentEmails(3);
    assertThat(emails)
        .extracting(email -> email.details().to().getFirst())
        .containsExactlyInAnyOrder(invited, withAccount, ofManager);
    assertThat(emails).extracting(OutgoingEmail::body).containsOnly(emails.getFirst().body());
    assertThat(managers()).containsExactly(manager.id());
  }

  /** The email is held back until the answer has arrived, so the answer can't have waited. */
  @Test
  void AC10_theAnswerDoesNotWaitForTheEmail() throws Exception {
    CountDownLatch answered = new CountDownLatch(1);
    when(smtp2GoClient.send(any(), any()))
        .thenAnswer(call -> {
          answered.await();
          return "smtp2go-1";
        });

    try {
      inviteEmail(invited).andExpect(status().isNoContent());
    } finally {
      answered.countDown();
    }
    sentEmails(1);
  }

  /** Users choose the name, so it could be a false warning with a link. */
  @Test
  void AC10_theEmailsNeverHaveTheNameOfTheGroup() throws Exception {
    addUserWithStation("W1ABC", LicenseType.AMATEUR);

    inviteEmail(invited);
    inviteCallsign("W1ABC");

    assertThat(sentEmails(2))
        .extracting(
            email -> email.body().subject() + email.body().htmlBody() + email.body().textBody())
        .allMatch(text -> text.contains("https://ncm.example.com/groups"))
        .noneMatch(text -> text.contains(GROUP_NAME) || text.contains("W1TST"));
  }

  @Test
  void AC11_someoneWhoSignsUpLaterSeesTheInvitationAndAcceptsIt() throws Exception {
    inviteEmail(invited.toUpperCase()).andExpect(status().isNoContent());

    AccountName user = addUser(invited);
    Cookie cookie = testLogin.signIn(user);
    String json =
        mockMvc
            .perform(get(INVITATIONS).cookie(cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].groupName").value(GROUP_NAME))
            .andExpect(jsonPath("$[0].groupCallsign").value("W1TST"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(Instant.parse(JsonPath.read(json, "$[0].expiresAt")))
        .isCloseTo(Instant.now().plus(7, ChronoUnit.DAYS), within(1, ChronoUnit.MINUTES));
    String invitationId = JsonPath.read(json, "$[0].id");

    accept(cookie, invitationId).andExpect(status().isNoContent());

    assertThat(managers()).containsExactlyInAnyOrder(manager.id(), user.id());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT added_by_user_id FROM group_manager WHERE user_id = ?",
                UUID.class,
                user.id()))
        .isEqualTo(manager.id());
    assertThat(invitedAddresses()).isEmpty();
    accept(cookie, invitationId).andExpect(status().isNotFound());
  }

  @Test
  void AC11_onlyTheInvitedUserSeesAcceptsOrDeclines() throws Exception {
    inviteEmail(invited);
    String id = invitationId();
    Cookie other = testLogin.signIn(addUser(newAddress()));
    Cookie admin = testLogin.signInWithCode(addAdmin());

    for (Cookie cookie : List.of(other, login)) {
      mockMvc.perform(get(INVITATIONS).cookie(cookie)).andExpect(jsonPath("$.length()").value(0));
      accept(cookie, id).andExpect(status().isNotFound());
      decline(cookie, id).andExpect(status().isNotFound());
    }
    accept(admin, id).andExpect(status().isForbidden());
    mockMvc.perform(get(INVITATIONS)).andExpect(status().isUnauthorized());

    assertThat(managers()).containsExactly(manager.id());
    assertThat(invitedAddresses()).containsExactly(invited);
  }

  @Test
  void AC11_aDeclinedInvitationIsGone() throws Exception {
    Cookie cookie = testLogin.signIn(addUser(invited));
    inviteEmail(invited);
    String id = invitationId();

    decline(cookie, id).andExpect(status().isNoContent());

    accept(cookie, id).andExpect(status().isNotFound());
    assertThat(invitedAddresses()).isEmpty();
    assertThat(managers()).containsExactly(manager.id());
  }

  @Test
  void AC11_afterSevenDaysItCanNeitherBeSeenNorAccepted() throws Exception {
    Cookie cookie = testLogin.signIn(addUser(invited));
    String other = newAddress();
    inviteEmail(invited);
    String id = invitationId();
    inviteEmail(other);

    jdbcTemplate.update(
        "UPDATE group_manager_invitation SET expires_at = expires_at - interval '7 days'"
            + " WHERE email = ?",
        invited);

    assertCannotBeUsed(cookie, id);
    groupManagerRecordService.deleteExpiredInvitations();
    assertThat(invitedAddresses()).containsExactly(other);
  }

  @Test
  void AC11_anInvitationToADeletedGroupCanNeitherBeSeenNorAccepted() throws Exception {
    Cookie cookie = testLogin.signIn(addUser(invited));
    inviteEmail(invited);
    String id = invitationId();

    testGroups.markDeleted(groupId);

    assertCannotBeUsed(cookie, id);
  }

  @Test
  void AC11_invitingAgainMakesTheInvitationLastLonger() throws Exception {
    inviteEmail(invited);
    jdbcTemplate.update("UPDATE group_manager_invitation SET expires_at = now()");

    inviteEmail(invited).andExpect(status().isNoContent());

    assertThat(invitedAddresses()).containsExactly(invited);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT expires_at > now() + interval '6 days' FROM group_manager_invitation",
                Boolean.class))
        .isTrue();
  }

  @Test
  void AC11_acceptingTwiceAtOnceAddsOneManager() throws Exception {
    Cookie cookie = testLogin.signIn(addUser(invited));
    inviteEmail(invited);
    String id = invitationId();

    List<Integer> answers = atOnce(() -> accept(cookie, id), () -> accept(cookie, id));

    assertThat(answers).containsExactlyInAnyOrder(204, 404);
    assertThat(managers()).hasSize(2);
  }

  @Test
  void AC11_whoWasAddedByCallsignMeanwhileCanStillAccept() throws Exception {
    AccountName user = addUser(invited);
    testStations.claim(user, testStations.add("W1ABC"));
    inviteEmail(invited);
    inviteCallsign("W1ABC");

    accept(testLogin.signIn(user), invitationId()).andExpect(status().isNoContent());

    assertThat(managers()).containsExactlyInAnyOrder(manager.id(), user.id());
  }

  @Test
  void AC12_anAddressGetsThreeInvitationsInAnHourWhoeverSendsThem() throws Exception {
    AccountName other = addUser(newAddress());
    UUID otherGroup = addGroup(other);
    inviteEmail(invited).andExpect(status().isNoContent());
    inviteEmail(invited.toUpperCase()).andExpect(status().isNoContent());
    inviteEmail(testLogin.signIn(other), otherGroup, invited).andExpect(status().isNoContent());
    jdbcTemplate.update("DELETE FROM group_manager_invitation");

    inviteEmail(invited)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TOO_MANY_INVITATIONS"));

    assertThat(invitedAddresses()).isEmpty();
    assertThat(sentEmails(3)).hasSize(3);
  }

  /** Callsigns and addresses count together. Refused ones don't count. */
  @Test
  void AC12_aUserSendsTwentyInvitationsInAnHour() throws Exception {
    addUserWithStation("W1ABC", LicenseType.AMATEUR);
    addUserWithStation("W1XYZ", LicenseType.AMATEUR);
    inviteCallsign("W1ABC").andExpect(status().isNoContent());
    for (int i = 0; i < 3; i++) {
      inviteEmail(invited).andExpect(status().isNoContent());
    }
    inviteEmail(invited).andExpect(status().isUnprocessableContent());
    inviteCallsign("W1ABC").andExpect(status().isConflict());

    for (int i = 4; i < 20; i++) {
      inviteEmail(newAddress()).andExpect(status().isNoContent());
    }

    for (ResultActions answer : List.of(inviteEmail(newAddress()), inviteCallsign("W1XYZ"))) {
      answer
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("TOO_MANY_INVITATIONS"));
    }
    assertThat(managers()).hasSize(2);
    assertThat(invitedAddresses()).hasSize(17);
  }

  @Test
  void AC12_manyInvitationsAtOnceCannotGoOverTheLimits() {
    long toOneAddress = IntStream.range(0, 10).parallel().filter(i -> isInvited(invited)).count();
    long toOthers = IntStream.range(0, 30).parallel().filter(i -> isInvited(newAddress())).count();

    assertThat(toOneAddress).isEqualTo(3);
    assertThat(toOthers).isEqualTo(17);
    assertThat(invitedAddresses()).hasSize(18);
  }

  /** Otherwise trying both would show that the address and the callsign are the same person's. */
  @Test
  void AC10_AC12_aFullLimitOfAnAddressSaysNothingAboutACallsign() throws Exception {
    testStations.claim(addUser(invited), testStations.add("W1ABC"));
    for (int i = 0; i < 3; i++) {
      inviteEmail(invited).andExpect(status().isNoContent());
    }
    inviteEmail(invited).andExpect(status().isUnprocessableContent());

    inviteCallsign("W1ABC").andExpect(status().isNoContent());
  }

  @Test
  void AC12_aFailedEmailUndoesNothingAndDoesNotCount(CapturedOutput log) throws Exception {
    jdbcTemplate.update("DELETE FROM email_limit");
    when(smtp2GoClient.send(any(), any())).thenThrow(new EmailRefusedException("HTTP 500"));
    addUserWithStation("W1ABC", LicenseType.AMATEUR);

    inviteCallsign("W1ABC").andExpect(status().isNoContent());
    inviteEmail(invited).andExpect(status().isNoContent());

    await().untilAsserted(() -> assertThat(countedEmails()).isZero());
    assertThat(managers()).hasSize(2);
    assertThat(invitedAddresses()).containsExactly(invited);
    assertThat(log).doesNotContain(invited, "W1ABC", GROUP_NAME);
  }

  @Test
  void AC9_AC10_onlyAManagerCanInvite() throws Exception {
    addUserWithStation("W1ABC", LicenseType.AMATEUR);
    Cookie other = testLogin.signIn(addUser(newAddress()));
    Cookie admin = testLogin.signInWithCode(addAdmin());

    inviteEmail(other, groupId, invited).andExpect(status().isNotFound());
    invite(other, groupId, "{\"callsign\": \"W1ABC\"}").andExpect(status().isNotFound());
    inviteEmail(login, UUID.randomUUID(), invited).andExpect(status().isNotFound());
    inviteEmail(admin, groupId, invited).andExpect(status().isForbidden());

    assertThat(managers()).containsExactly(manager.id());
    assertThat(invitedAddresses()).isEmpty();
    verifyNoInteractions(smtp2GoClient);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"callsign\": \" \"}",
        "{\"email\": \"\"}",
        "{\"email\": \"no-address\"}",
        "{\"callsign\": \"W1ABC\", \"email\": \"a@example.com\"}",
      })
  void AC9_AC10_eitherACallsignOrAnAddressIsNeeded(String json) throws Exception {
    invite(login, groupId, json)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecordedWithoutPersonalData() throws Exception {
    addUserWithStation("W1ABC", LicenseType.AMATEUR);
    AccountName admin = addAdmin();
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);
    String ownAddress = userAccountService.getEmail(manager);

    invite(cookie, groupId, "{\"callsign\": \"W1ABC\"}").andExpect(status().isNoContent());
    inviteEmail(cookie, groupId, ownAddress).andExpect(status().isNoContent());
    accept(cookie, invitationId()).andExpect(status().isNoContent());
    inviteEmail(cookie, groupId, ownAddress).andExpect(status().isNoContent());
    decline(cookie, invitationId()).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(manager.id()))
        .hasSize(5)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT detail FROM admin_action WHERE subject_id = ? ORDER BY id",
                String.class,
                manager.id().toString()))
        .containsExactly(
            "Manager of a Group added: " + groupId,
            "Manager of a Group invited: " + groupId,
            "Invitation to a Group accepted: " + groupId,
            "Manager of a Group invited: " + groupId,
            "Invitation to a Group declined: " + groupId);
  }

  private interface Request {

    ResultActions send() throws Exception;
  }

  /** Both are in the middle of their work when the Group is unlocked. Returns both answers. */
  private List<Integer> atOnce(Request first, Request second) {
    return whileWaitingForTheGroup(() -> {}, first, second);
  }

  /** {@code change} is made while both are in the middle of their work. */
  private List<Integer> whileWaitingForTheGroup(Runnable change, Request first, Request second) {
    List<CompletableFuture<Integer>> started =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.queryForList("SELECT id FROM ncm_group FOR UPDATE");
          List<CompletableFuture<Integer>> requests =
              Stream.of(first, second)
                  .map(request -> CompletableFuture.supplyAsync(() -> statusOf(request)))
                  .toList();
          testStations.awaitWaitingLocks(2);
          change.run();
          return requests;
        });
    return started.stream().map(CompletableFuture::join).toList();
  }

  private int countedEmails() {
    return jdbcTemplate.queryForObject(
        "SELECT coalesce(sum(cardinality(sent_at)), 0) FROM email_limit", Integer.class);
  }

  private static int statusOf(Request request) {
    try {
      return request.send().andReturn().getResponse().getStatus();
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  private boolean isInvited(String address) {
    return statusOf(() -> inviteEmail(address)) == 204;
  }

  private void assertCannotBeUsed(Cookie cookie, String invitationId) throws Exception {
    mockMvc.perform(get(INVITATIONS).cookie(cookie)).andExpect(jsonPath("$.length()").value(0));
    accept(cookie, invitationId).andExpect(status().isNotFound());
    decline(cookie, invitationId).andExpect(status().isNotFound());
    assertThat(managers()).containsExactly(manager.id());
  }

  private ResultActions inviteCallsign(String callsign) throws Exception {
    return invite(login, groupId, "{\"callsign\": \"%s\"}".formatted(callsign));
  }

  private ResultActions inviteEmail(String address) throws Exception {
    return inviteEmail(login, groupId, address);
  }

  private ResultActions inviteEmail(Cookie cookie, UUID id, String address) throws Exception {
    return invite(cookie, id, "{\"email\": \"%s\"}".formatted(address));
  }

  private ResultActions invite(Cookie cookie, UUID id, String json) throws Exception {
    return send(
        post("/api/v1/groups/" + id + "/manager-invitations")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json),
        cookie);
  }

  private ResultActions accept(Cookie cookie, String id) throws Exception {
    return send(post(INVITATIONS + "/" + id + "/accept"), cookie);
  }

  private ResultActions decline(Cookie cookie, String id) throws Exception {
    return send(delete(INVITATIONS + "/" + id), cookie);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie)
      throws Exception {
    return mockMvc.perform(request.cookie(cookie).with(csrfToken()));
  }

  private List<OutgoingEmail> sentEmails(int number) {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS).times(number)).send(any(), sent.capture());
    return sent.getAllValues();
  }

  private List<UUID> managers() {
    return jdbcTemplate.queryForList(
        "SELECT user_id FROM group_manager WHERE group_id = ?", UUID.class, groupId);
  }

  private List<String> invitedAddresses() {
    return jdbcTemplate.queryForList("SELECT email FROM group_manager_invitation", String.class);
  }

  private String invitationId() {
    return jdbcTemplate.queryForObject("SELECT id FROM group_manager_invitation", String.class);
  }

  private UUID addGroup(AccountName user) {
    UUID id = testGroups.add(GROUP_NAME);
    testGroups.addManager(id, user);
    return id;
  }

  private AccountName addUserWithStation(String callsign, LicenseType type) {
    AccountName user = addUser(newAddress());
    testStations.claim(user, testStations.add(callsign, type));
    return user;
  }

  private AccountName addAdmin() {
    return testAdmins.add(newAddress(), "password-for-tests");
  }

  private AccountName addUser(String address) {
    return testUsers.add(address, "password-for-tests");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
