package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.WaitingRequests;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.UserAccountService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** What Admins change of any Group, and how they restore one (spec A3.7 AC2, AC3, AC4, AC6). */
class AdminGroupChangesIntegrationTest extends IntegrationTest {

  private final MockMvc mockMvc;
  private final GroupRecordService groupRecordService;
  private final GroupManagerRecordService groupManagerRecordService;
  private final UserAccountService userAccountService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final WaitingRequests waitingRequests;
  private final JdbcTemplate jdbcTemplate;
  private AccountName admin;
  private Cookie login;
  private AccountName manager;
  private UUID groupId;

  @Autowired
  AdminGroupChangesIntegrationTest(
      MockMvc mockMvc,
      GroupRecordService groupRecordService,
      GroupManagerRecordService groupManagerRecordService,
      UserAccountService userAccountService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      WaitingRequests waitingRequests,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.groupRecordService = groupRecordService;
    this.groupManagerRecordService = groupManagerRecordService;
    this.userAccountService = userAccountService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.waitingRequests = waitingRequests;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addGroupAndLogIn() throws Exception {
    groupId = testGroups.add("Test Club");
    manager = addManager();
    admin =
        testAdmins.addWithCompletedSetup(UUID.randomUUID() + "@example.com", "password-for-tests");
    login = testLogin.signInWithCode(admin);
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  /** AC3: a description or website in the request has no effect. */
  @Test
  void AC2_AC3_anAdminChangesNameTypeAndCallsignAndNothingElse() throws Exception {
    jdbcTemplate.update(
        "UPDATE ncm_group SET description = 'About us', website = 'https://example.com'");

    send(json(
            put(path("/names")),
            """
            {"name": " New name ", "groupTypeId": "%s", "callsign": " w1new ", "version": 0,
             "description": "Changed", "website": "https://changed.example"}
            """
                .formatted(testGroups.defaultId("group_type", "Social"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("New name"))
        .andExpect(jsonPath("$.groupType").value("Social"))
        .andExpect(jsonPath("$.callsign").value("w1new"))
        .andExpect(jsonPath("$.description").value("About us"))
        .andExpect(jsonPath("$.website").value("https://example.com"))
        .andExpect(jsonPath("$.version").value(1));

    send(get(path(""))).andExpect(jsonPath("$.name").value("New name"));
    assertRecorded("GROUP_INFORMATION_CHANGED", null);
  }

  /** A typed Group Type belongs to the User who typed it, and an Admin is none. */
  @Test
  void AC2_anAdminChoosesOnlyADefaultTypeOrKeepsTheOneThatTheGroupHas() throws Exception {
    UUID custom = testGroups.addCustom("group_type", "Hiking", manager);

    changeNames(custom, 0)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("GROUP_TYPE_UNKNOWN"));
    assertNothingRecorded();

    jdbcTemplate.update("UPDATE ncm_group SET group_type_id = ?", custom);
    changeNames(custom, 0).andExpect(status().isOk());
    assertThat(jdbcTemplate.queryForObject("SELECT group_type_id FROM ncm_group", UUID.class))
        .isEqualTo(custom);
  }

  @Test
  void AC2_aChangeByAManagerIsNeverOverwritten() throws Exception {
    jdbcTemplate.update("UPDATE ncm_group SET version = 1, name = 'By a manager'");

    changeNames(club(), 0)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));

    send(get(path(""))).andExpect(jsonPath("$.name").value("By a manager"));
    assertNothingRecorded();
  }

  @Test
  void AC2_ofTwoAdminsAtOnceOnlyOneChangesTheGroup() throws Exception {
    Cookie another = loginOfAnotherAdmin();

    assertThat(
            waitingRequests.sendAtOnce(
                () -> changeNames(club(), 0), () -> send(names(club(), 0), another)))
        .containsExactlyInAnyOrder(200, 409);
  }

  @Test
  void AC2_theSameLimitsHoldAsForAManager() throws Exception {
    send(json(
            put(path("/names")),
            "{\"name\": \" \", \"groupTypeId\": \"%s\", \"callsign\": \"A\", \"version\": 0}"
                .formatted(club())))
        .andExpect(status().isBadRequest());
    send(json(
            put(path("/names")),
            "{\"name\": \"A\", \"groupTypeId\": \"%s\", \"callsign\": \"A\"}".formatted(club())))
        .andExpect(status().isBadRequest());
    send(json(put(path("/names")), "{\"name\": \"A\", \"callsign\": \"A\", \"version\": 0}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void AC2_anAdminAddsChangesMovesAndRemovesFrequencies() throws Exception {
    addFrequency(testGroups.defaultId("band", "2m"), "146.520").andExpect(status().isCreated());
    addFrequency(testGroups.defaultId("band", "70cm"), "446.000").andExpect(status().isCreated());
    UUID first = frequencyId("146.520");
    UUID second = frequencyId("446.000");

    send(json(
            put(path("/frequencies/" + first)),
            "{\"bandId\": \"%s\", \"frequency\": \"146.550\", \"version\": 0}"
                .formatted(testGroups.defaultId("band", "2m"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));
    send(json(
            put(path("/frequencies/order")),
            """
            {"frequencies": [{"id": "%s", "version": 0}, {"id": "%s", "version": 1}]}
            """
                .formatted(second, first)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].frequency").value(contains("446.000", "146.550")));
    send(delete(path("/frequencies/" + first)).param("version", "1"))
        .andExpect(status().isConflict());
    send(delete(path("/frequencies/" + first)).param("version", "2"))
        .andExpect(status().isNoContent());

    send(get(path("")))
        .andExpect(jsonPath("$.frequencies[*].frequency").value(contains("446.000")));
    String recorded = by(admin, "GROUP_FREQUENCIES_CHANGED");
    assertThat(testAdminActions.on(groupId))
        .containsExactly(recorded, recorded, recorded, recorded, recorded);
  }

  /** The custom Bands of Users are private, unless the Group uses them already. */
  @Test
  void AC2_anAdminCannotChooseTheCustomBandOfAUser() throws Exception {
    UUID custom = testGroups.addCustom("band", "Packet", manager);

    addFrequency(custom, "145.010")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
    assertNothingRecorded();

    jdbcTemplate.update(
        "INSERT INTO group_frequency (id, group_id, band_id, frequency, position)"
            + " VALUES (gen_random_uuid(), ?, ?, '145.030', 0)",
        groupId,
        custom);
    addFrequency(custom, "145.010").andExpect(status().isCreated());
  }

  @Test
  void AC2_anAdminRemovesAManagerWhoThenHasNoAccess() throws Exception {
    AccountName other = addManager();
    invite(userAccountService.getEmail(other));

    remove(other).andExpect(status().isNoContent());

    send(removal(UUID.randomUUID())).andExpect(status().isNotFound());
    assertThat(
            mockMvc
                .perform(get("/api/v1/groups/" + groupId).cookie(testLogin.signIn(other)))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(404);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT is_ended FROM group_manager_invitation", Boolean.class))
        .isTrue();
    assertRecorded("GROUP_MANAGER_REMOVED", "User: " + other.id());
  }

  @Test
  void AC2_anAdminCannotRemoveTheLastActiveManagerEither() throws Exception {
    AccountName suspended = addManager();
    testUsers.suspend(suspended);

    remove(manager)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("LAST_MANAGER"));
    assertNothingRecorded();

    remove(suspended).andExpect(status().isNoContent());
  }

  @Test
  void AC2_twoAdminsAtOnceCannotRemoveTheLastTwoManagers() throws Exception {
    AccountName other = addManager();
    Cookie another = loginOfAnotherAdmin();

    assertThat(
            waitingRequests.sendAtOnce(
                () -> remove(manager), () -> send(removal(idOf(other)), another)))
        .containsExactlyInAnyOrder(204, 422);

    assertThat(groupManagerRecordService.findManagersForAdmin(groupId)).hasSize(1);
  }

  @Test
  void AC2_anAdminAndAManagerAtOnceCannotRemoveEachOthersLastOne() throws Exception {
    AccountName other = addManager();
    Cookie asOther = testLogin.signIn(other);

    List<Integer> answers =
        waitingRequests.sendAtOnce(
            () -> remove(manager),
            () -> send(delete("/api/v1/groups/" + groupId + "/managers/" + idOf(other)), asOther));

    assertThat(answers).containsExactlyInAnyOrder(204, 422);
  }

  @Test
  void AC2_anAdminSeesAndWithdrawsAnOpenInvitation() throws Exception {
    invite("open@example.com");
    send(get(path("/manager-invitations")))
        .andExpect(jsonPath("$[*].email").value(contains("open@example.com")));
    UUID id = jdbcTemplate.queryForObject("SELECT id FROM group_manager_invitation", UUID.class);

    send(delete(path("/manager-invitations/" + id))).andExpect(status().isNoContent());

    send(delete(path("/manager-invitations/" + id))).andExpect(status().isNotFound());
    assertRecorded("GROUP_INVITATION_WITHDRAWN", null);
  }

  @Test
  void AC4_aRestoredGroupHasEverythingAgainButItsInvitations() throws Exception {
    addFrequency(testGroups.defaultId("band", "2m"), "146.520");
    invite("open@example.com");
    groupRecordService.markDeleted(groupId, manager);
    Cookie asManager = testLogin.signIn(manager);
    send(get("/api/v1/groups/" + groupId), asManager).andExpect(status().isNotFound());

    restore(login)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isDeleted").value(false))
        .andExpect(jsonPath("$.frequencies.length()").value(1))
        .andExpect(jsonPath("$.version").value(2));

    send(get("/api/v1/groups/" + groupId), asManager)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(2));
    send(get(path("/manager-invitations"))).andExpect(jsonPath("$.length()").value(0));
    assertThat(testAdminActions.on(groupId))
        .containsExactly(by(admin, "GROUP_FREQUENCIES_CHANGED"), by(admin, "GROUP_RESTORED"));
  }

  @Test
  void AC4_twoAdminsAtOnceRestoreItOnceAndBothSeeIt() throws Exception {
    testGroups.markDeleted(groupId);
    Cookie another = loginOfAnotherAdmin();

    assertThat(waitingRequests.sendAtOnce(() -> restore(login), () -> restore(another)))
        .containsExactly(200, 200);

    assertThat(testAdminActions.on(groupId)).hasSize(1);
  }

  /** Nothing of a Group is unique, so another one with its name is no obstacle. */
  @Test
  void AC4_aGroupComesBackAlsoIfItsNameIsUsedAgainAndNobodyCanManageIt() throws Exception {
    testGroups.markDeleted(groupId);
    testGroups.add("Test Club");
    testUsers.delete(manager);

    restore(login).andExpect(status().isOk());

    send(json(
            post("/api/v1/admin/groups/search"),
            "{\"text\": \"\", \"isWithoutActiveManager\": true}"))
        .andExpect(jsonPath("$.content.length()").value(2));
    testUsers.restore(manager);
    send(get("/api/v1/groups/" + groupId), testLogin.signIn(manager)).andExpect(status().isOk());
  }

  @Test
  void AC4_aDeletedGroupCannotBeChangedBeforeItIsRestored() throws Exception {
    addManager();
    testGroups.markDeleted(groupId);

    changeNames(club(), 0).andExpect(status().isNotFound());
    addFrequency(testGroups.defaultId("band", "2m"), "146.520").andExpect(status().isNotFound());
    remove(manager).andExpect(status().isNotFound());

    assertNothingRecorded();
  }

  /** Only IDs and fixed texts. */
  @Test
  void AC6_theRecordHasNoNamesCallsignsOrAddresses() throws Exception {
    AccountName other = addManager();
    changeNames(club(), 0);
    remove(other);

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT concat_ws(' ', subject_id, detail) FROM admin_action WHERE subject_id = ?"
                    + " ORDER BY id",
                String.class,
                groupId.toString()))
        .containsExactly(groupId.toString(), groupId + " User: " + other.id());
  }

  private void assertRecorded(String kind, String detail) {
    assertThat(testAdminActions.on(groupId)).containsExactly(by(admin, kind));
    assertThat(testAdminActions.detailsOn(groupId)).containsExactly(detail);
  }

  private void assertNothingRecorded() {
    assertThat(testAdminActions.on(groupId)).isEmpty();
  }

  private AccountName addManager() {
    AccountName user = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
    testGroups.addManager(groupId, user);
    return user;
  }

  private Cookie loginOfAnotherAdmin() throws Exception {
    return testLogin.signInWithCode(
        testAdmins.addWithCompletedSetup(UUID.randomUUID() + "@example.com", "password-for-tests"));
  }

  private void invite(String email) {
    groupManagerRecordService.saveInvitation(groupId, email, manager);
  }

  private UUID idOf(AccountName user) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM group_manager WHERE user_id = ?", UUID.class, user.id());
  }

  private UUID frequencyId(String frequency) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM group_frequency WHERE frequency = ?", UUID.class, frequency);
  }

  private ResultActions restore(Cookie cookie) throws Exception {
    return send(post(path("/restore")), cookie);
  }

  private ResultActions remove(AccountName user) throws Exception {
    return send(removal(idOf(user)));
  }

  private MockHttpServletRequestBuilder removal(UUID managerId) {
    return delete(path("/managers/" + managerId));
  }

  private ResultActions addFrequency(UUID bandId, String frequency) throws Exception {
    return send(
        json(
            post(path("/frequencies")),
            "{\"bandId\": \"%s\", \"frequency\": \"%s\"}".formatted(bandId, frequency)));
  }

  private ResultActions changeNames(UUID groupTypeId, long version) throws Exception {
    return send(names(groupTypeId, version));
  }

  private MockHttpServletRequestBuilder names(UUID groupTypeId, long version) {
    return json(
        put(path("/names")),
        "{\"name\": \"Changed\", \"groupTypeId\": \"%s\", \"callsign\": \"W1NEW\", \"version\": %d}"
            .formatted(groupTypeId, version));
  }

  private UUID club() {
    return testGroups.defaultId("group_type", "Club");
  }

  private String path(String rest) {
    return "/api/v1/admin/groups/" + groupId + rest;
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String body) {
    return request.contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
    return send(request, login);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie)
      throws Exception {
    return mockMvc.perform(request.cookie(cookie).with(csrfToken()));
  }
}
