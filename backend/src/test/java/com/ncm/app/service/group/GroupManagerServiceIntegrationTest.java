package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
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
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.WaitingRequests;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.account.UserAccountService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Managers see, remove and leave each other, and withdraw invitations (spec A3.3 AC4, AC5). */
class GroupManagerServiceIntegrationTest extends IntegrationTest {

  private static final String INVITATIONS = "/api/v1/account/group-invitations";

  private final MockMvc mockMvc;
  private final GroupManagerRecordService groupManagerRecordService;
  private final UserAccountService userAccountService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final WaitingRequests waitingRequests;
  private final JdbcTemplate jdbcTemplate;
  private AccountName manager;
  private AccountName other;
  private Cookie login;
  private UUID groupId;

  @Autowired
  GroupManagerServiceIntegrationTest(
      MockMvc mockMvc,
      GroupManagerRecordService groupManagerRecordService,
      UserAccountService userAccountService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      WaitingRequests waitingRequests,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.groupManagerRecordService = groupManagerRecordService;
    this.userAccountService = userAccountService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.waitingRequests = waitingRequests;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addGroupWithTwoManagers() throws Exception {
    groupId = testGroups.add("Test Club");
    manager = addManager();
    other = addManager();
    login = testLogin.signIn(manager);
  }

  @AfterEach
  void deleteEverything() {
    testGroups.deleteAll();
    testStations.deleteAll();
  }

  /** §5.3: never the address of someone who has a Station, and nothing else about anybody. */
  @Test
  void AC4_managersSeeEachOtherByCallsignAndNameOrElseByAddress() throws Exception {
    addStation(other, "W1ABC", LicenseType.AMATEUR, "Ada", "Example");
    jdbcTemplate.update("UPDATE station SET changed_first_name = 'Addie'");

    send(get(path("/managers")), login)
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    [{"id": "%s", "callsign": null, "firstName": null, "lastName": null,
                      "email": "%s", "isYou": true},
                     {"id": "%s", "callsign": "W1ABC", "firstName": "Addie", "lastName": "Example",
                      "email": null, "isYou": false}]
                    """
                        .formatted(
                            idOf(manager), userAccountService.getEmail(manager), idOf(other)),
                    JsonCompareMode.STRICT));
  }

  @Test
  void AC4_theStationIsTheOneThatTheUserChoseAndNeverADeactivatedOne() throws Exception {
    addStation(other, "W1ABC", LicenseType.AMATEUR, "Ada", "Example");
    addStation(other, "WABC123", LicenseType.GMRS, "Ada", "Example");
    assertThat(callsignOfOther()).isEqualTo("W1ABC");

    jdbcTemplate.update("UPDATE user_account SET is_gmrs_station_chosen = true");
    assertThat(callsignOfOther()).isEqualTo("WABC123");

    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE callsign = 'WABC123'");
    assertThat(callsignOfOther()).isEqualTo("W1ABC");

    jdbcTemplate.update("UPDATE station SET is_deactivated = true");
    send(get(path("/managers")), login)
        .andExpect(jsonPath("$[1].callsign").isEmpty())
        .andExpect(jsonPath("$[1].email").value(userAccountService.getEmail(other)));
  }

  /** A suspended one must be visible, or nobody could remove them before the suspension ends. */
  @Test
  void AC4_deletedAccountsAreNotShownAndSuspendedOnesLookLikeTheOthers() throws Exception {
    testUsers.suspend(other);
    testUsers.delete(addManager());

    send(get(path("/managers")), login)
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[1].id").value(idOf(other).toString()))
        .andExpect(jsonPath("$[1].email").value(userAccountService.getEmail(other)))
        .andExpect(jsonPath("$[1].length()").value(6));
  }

  @Test
  void AC4_managersSeeTheOpenInvitationsOfThisGroupOnly() throws Exception {
    invite(groupId, "b@example.com");
    invite(groupId, "a@example.com");
    invite(groupId, "ended@example.com");
    jdbcTemplate.update(
        "UPDATE group_manager_invitation SET expires_at = now() WHERE email LIKE 'ended%'");
    invite(testGroups.add("Other Club"), "of-another@example.com");

    send(get(path("/manager-invitations")), login)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].email").value(contains("a@example.com", "b@example.com")))
        .andExpect(jsonPath("$[0].expiresAt").isNotEmpty())
        .andExpect(jsonPath("$[0].length()").value(3));
  }

  @Test
  void AC4_aWithdrawnInvitationIsGoneForEveryone() throws Exception {
    AccountName invited = addUser();
    invite(groupId, userAccountService.getEmail(invited));
    UUID id = invitationId();

    withdraw(login, id).andExpect(status().isNoContent());

    withdraw(login, id).andExpect(status().isNotFound());
    accept(testLogin.signIn(invited), id).andExpect(status().isNotFound());
    send(get(path("/manager-invitations")), login).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void AC4_AC5_managersAndInvitationsOfAnotherGroupCannotBeRemovedFromThisOne() throws Exception {
    UUID otherGroup = testGroups.add("Other Club");
    AccountName ofAnother = addUser();
    testGroups.addManager(otherGroup, ofAnother);
    testGroups.addManager(otherGroup, addUser());
    invite(otherGroup, "of-another@example.com");

    remove(login, idOf(ofAnother)).andExpect(status().isNotFound());
    withdraw(login, invitationId()).andExpect(status().isNotFound());

    assertThat(idOf(ofAnother)).isNotNull();
    assertThat(invitationId()).isNotNull();
  }

  @Test
  void AC5_aRemovedManagerHasNoAccessAnyMore() throws Exception {
    Cookie loginOfOther = testLogin.signIn(other);
    UUID id = idOf(other);

    remove(login, id).andExpect(status().isNoContent());

    remove(login, id).andExpect(status().isNotFound());
    assertThat(managers()).containsExactly(manager.id());
    send(get(path("")), loginOfOther).andExpect(status().isNotFound());
    send(get("/api/v1/groups"), loginOfOther).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void AC5_aManagerLeavesButNotTheLastOneWhoCanLogIn() throws Exception {
    remove(testLogin.signIn(other), idOf(other)).andExpect(status().isNoContent());
    testUsers.suspend(addManager());
    testUsers.delete(addManager());

    remove(login, idOf(manager))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("LAST_MANAGER"));

    assertThat(managers()).hasSize(3).contains(manager.id());
  }

  @Test
  void AC5_aSuspendedManagerCanBeRemovedAlsoByTheLastActiveOne() throws Exception {
    testUsers.suspend(other);

    remove(login, idOf(other)).andExpect(status().isNoContent());

    assertThat(managers()).containsExactly(manager.id());
  }

  @Test
  void AC5_theLastTwoCannotBothLeaveAtOnce() throws Exception {
    Cookie loginOfOther = testLogin.signIn(other);
    UUID first = idOf(manager);
    UUID second = idOf(other);

    List<Integer> answers =
        waitingRequests.sendAtOnce(() -> remove(login, first), () -> remove(loginOfOther, second));

    assertThat(answers).containsExactlyInAnyOrder(204, 422);
    assertThat(managers()).hasSize(1);
  }

  /** Whoever is removed first can't remove anybody, also if enough managers are left. */
  @Test
  void AC5_ofTwoWhoRemoveEachOtherAtOnceOneStays() throws Exception {
    AccountName third = addManager();
    Cookie loginOfOther = testLogin.signIn(other);
    UUID first = idOf(manager);
    UUID second = idOf(other);

    List<Integer> answers =
        waitingRequests.sendAtOnce(() -> remove(login, second), () -> remove(loginOfOther, first));

    assertThat(answers).containsExactlyInAnyOrder(204, 404);
    assertThat(managers()).hasSize(2).contains(third.id());
  }

  @Test
  void AC5_whoIsRemovedMeanwhileNeitherAddsNorInvitesAnyone() throws Exception {
    addStation(addUser(), "W1NEW", LicenseType.AMATEUR, "New", "Example");

    List<Integer> answers =
        waitingRequests.sendDuring(
            () -> jdbcTemplate.update("DELETE FROM group_manager WHERE user_id = ?", manager.id()),
            () -> inviteByRequest("{\"callsign\": \"W1NEW\"}"),
            () -> inviteByRequest("{\"email\": \"new@example.com\"}"));

    assertThat(answers).containsExactly(404, 404);
    assertThat(managers()).containsExactly(other.id());
    assertThat(invitations()).isZero();
  }

  /**
   * The managers still see the invitation. If it disappeared together with the manager, they would
   * know that manager's address, which §5.3 doesn't show them.
   */
  @Test
  void AC5_nobodyComesBackWithAnOlderInvitationAndTheListDoesNotTell() throws Exception {
    addStation(other, "W1ABC", LicenseType.AMATEUR, "Ada", "Example");
    String address = userAccountService.getEmail(other);
    Cookie loginOfOther = testLogin.signIn(other);
    invite(groupId, address);
    invite(groupId, "someone-else@example.com");
    String before = invitationsAsShown();

    remove(login, idOf(other)).andExpect(status().isNoContent());

    assertThat(invitationsAsShown()).isEqualTo(before);
    send(get(INVITATIONS), loginOfOther).andExpect(jsonPath("$.length()").value(0));
    UUID id = invitationIdOf(address);
    accept(loginOfOther, id).andExpect(status().isNotFound());
    send(delete(INVITATIONS + "/" + id), loginOfOther).andExpect(status().isNotFound());
    assertThat(managers()).containsExactly(manager.id());

    invite(groupId, address);
    accept(loginOfOther, id).andExpect(status().isNoContent());
    assertThat(managers()).containsExactlyInAnyOrder(manager.id(), other.id());
  }

  /** The invitation is ended after NCM found it, but before it is used. */
  @Test
  void AC5_whoIsRemovedWhileAcceptingDoesNotComeBack() throws Exception {
    invite(groupId, userAccountService.getEmail(other));
    Cookie loginOfOther = testLogin.signIn(other);
    UUID id = invitationId();
    UUID managerId = idOf(other);

    List<Integer> answers =
        waitingRequests.sendDuring(
            () -> groupManagerRecordService.removeManager(groupId, managerId),
            () -> accept(loginOfOther, id));

    assertThat(answers).containsExactly(404);
    assertThat(managers()).containsExactly(manager.id());
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecordedWithoutPersonalData() throws Exception {
    invite(groupId, "someone@example.com");
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    withdraw(cookie, invitationId()).andExpect(status().isNoContent());
    remove(cookie, idOf(other)).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(manager.id()))
        .hasSize(2)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsExactly(
            "Invitation to a Group withdrawn: " + groupId,
            "Manager of a Group removed: " + groupId);
  }

  private ResultActions remove(Cookie cookie, UUID managerId) throws Exception {
    return send(delete(path("/managers/" + managerId)), cookie);
  }

  private ResultActions withdraw(Cookie cookie, UUID invitationId) throws Exception {
    return send(delete(path("/manager-invitations/" + invitationId)), cookie);
  }

  private ResultActions accept(Cookie cookie, UUID invitationId) throws Exception {
    return send(post(INVITATIONS + "/" + invitationId + "/accept"), cookie);
  }

  private ResultActions inviteByRequest(String json) throws Exception {
    return send(
        post(path("/manager-invitations")).contentType(MediaType.APPLICATION_JSON).content(json),
        login);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie)
      throws Exception {
    return mockMvc.perform(request.cookie(cookie).with(csrfToken()));
  }

  private String path(String rest) {
    return "/api/v1/groups/" + groupId + rest;
  }

  /** Without an email. */
  private void invite(UUID group, String address) {
    groupManagerRecordService.saveInvitation(group, address, manager);
  }

  private String invitationsAsShown() throws Exception {
    return send(get(path("/manager-invitations")), login)
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private String callsignOfOther() throws Exception {
    return JsonPath.read(
        send(get(path("/managers")), login).andReturn().getResponse().getContentAsString(),
        "$[1].callsign");
  }

  private UUID invitationId() {
    return jdbcTemplate.queryForObject("SELECT id FROM group_manager_invitation", UUID.class);
  }

  private UUID invitationIdOf(String address) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM group_manager_invitation WHERE email = ?", UUID.class, address);
  }

  private int invitations() {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM group_manager_invitation", Integer.class);
  }

  private UUID idOf(AccountName user) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM group_manager WHERE user_id = ?", UUID.class, user.id());
  }

  private List<UUID> managers() {
    return jdbcTemplate.queryForList(
        "SELECT user_id FROM group_manager WHERE group_id = ?", UUID.class, groupId);
  }

  private void addStation(
      AccountName user, String callsign, LicenseType type, String firstName, String lastName) {
    long id = testStations.add(callsign, type);
    testStations.claim(user, id);
    jdbcTemplate.update(
        "UPDATE station SET first_name = ?, last_name = ? WHERE id = ?", firstName, lastName, id);
  }

  private AccountName addManager() {
    AccountName user = addUser();
    testGroups.addManager(groupId, user);
    return user;
  }

  private AccountName addUser() {
    return testUsers.add(newAddress(), "password-for-tests");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
