package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** A manager opens a Group and changes its information (spec A3.3 AC2, AC6). */
class GroupInformationIntegrationTest extends IntegrationTest {

  private final MockMvc mockMvc;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final WaitingRequests waitingRequests;
  private final JdbcTemplate jdbcTemplate;
  private AccountName manager;
  private Cookie login;
  private UUID groupId;

  @Autowired
  GroupInformationIntegrationTest(
      MockMvc mockMvc,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      WaitingRequests waitingRequests,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.waitingRequests = waitingRequests;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addGroup() throws Exception {
    manager = addUser();
    login = testLogin.signIn(manager);
    groupId = testGroups.add("Test Club");
    testGroups.addManager(groupId, manager);
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
    jdbcTemplate.update("DELETE FROM band WHERE NOT is_default");
  }

  @Test
  void AC2_aManagerSeesEverythingAboutTheGroup() throws Exception {
    jdbcTemplate.update(
        "INSERT INTO group_frequency (id, group_id, band_id, frequency, position)"
            + " VALUES (gen_random_uuid(), ?, ?, '7.200', 1), (gen_random_uuid(), ?, ?, '146.520', 0)",
        groupId,
        testGroups.defaultId("band", "40m"),
        groupId,
        testGroups.defaultId("band", "2m"));

    getGroup()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(groupId.toString()))
        .andExpect(jsonPath("$.name").value("Test Club"))
        .andExpect(jsonPath("$.groupType").value("Club"))
        .andExpect(jsonPath("$.callsign").value("W1TST"))
        .andExpect(jsonPath("$.website").isEmpty())
        .andExpect(jsonPath("$.logoVersion").isEmpty())
        .andExpect(jsonPath("$.version").value(0))
        .andExpect(jsonPath("$.frequencies[*].bandName").value(contains("2m", "40m")))
        .andExpect(header().string("Cache-Control", containsString("no-store")));
  }

  @Test
  void AC2_aManagerChangesTheInformationAndRemovesWebsiteAndDescription() throws Exception {
    change(
            login,
            """
            {"name": " New Club ", "groupType": {"name": "Scouts"}, "callsign": " k9new ",
             "website": "https://example.com/club", "description": "First\\nSecond", "version": 0}
            """)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));
    getGroup()
        .andExpect(jsonPath("$.name").value("New Club"))
        .andExpect(jsonPath("$.groupType").value("Scouts"))
        .andExpect(jsonPath("$.callsign").value("k9new"))
        .andExpect(jsonPath("$.website").value("https://example.com/club"))
        .andExpect(jsonPath("$.description").value("First\nSecond"))
        .andExpect(jsonPath("$.version").value(1));

    change(
            login,
            """
            {"name": "New Club", "groupType": {"name": "Scouts"}, "callsign": "k9new",
             "website": "", "description": " ", "version": 1}
            """)
        .andExpect(status().isOk());
    getGroup()
        .andExpect(jsonPath("$.website").isEmpty())
        .andExpect(jsonPath("$.description").isEmpty());
  }

  @ParameterizedTest
  @CsvSource({
    "name, ' '",
    "callsign, 123456789012345678901",
    "website, javascript:alert(1)",
    "website, example.com",
    "description, a\\u0000b",
  })
  void AC2_wrongValuesAreRefused(String field, String value) throws Exception {
    change(
            login,
            """
            {"name": "New Club", "groupType": {"name": "Club"}, "callsign": "W1TST", "version": 0, "%s": "%s"}
            """
                .formatted(field, value))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "null",
        "{}",
        "{\"name\": \" \"}",
        "{\"name\": \"123456789 123456789 123456789 123456789 123456789 1\"}",
        "{\"id\": \"00000000-0000-0000-0000-000000000000\", \"name\": \"Club\"}"
      })
  void AC2_aWrongGroupTypeIsRefused(String groupType) throws Exception {
    changeType(login, groupType, 0).andExpect(status().isBadRequest());
  }

  /** A chosen one is sent with its ID, so a new name doesn't matter (A3.7 AC5). */
  @Test
  void AC2_aTypeIsChosenByItsIdAndOnlyOneThatTheManagerCanChoose() throws Exception {
    UUID own = testGroups.addCustom("group_type", "Youth", manager);
    UUID ofAnotherUser = testGroups.addCustom("group_type", "Secret", addUser());

    changeType(login, chosen(ofAnotherUser), 0)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("GROUP_TYPE_UNKNOWN"));
    changeType(login, chosen(UUID.randomUUID()), 0)
        .andExpect(jsonPath("$.code").value("GROUP_TYPE_UNKNOWN"));
    getGroup().andExpect(jsonPath("$.version").value(0));

    changeType(login, chosen(own), 0).andExpect(jsonPath("$.groupType").value("Youth"));
    changeType(login, chosen(testGroups.defaultId("group_type", "Scouts")), 1)
        .andExpect(jsonPath("$.groupType").value("Scouts"));
    jdbcTemplate.update("UPDATE group_type SET is_deleted = true WHERE id = ?", own);
    changeType(login, chosen(own), 2).andExpect(jsonPath("$.code").value("GROUP_TYPE_UNKNOWN"));
  }

  @Test
  void AC6_aChangeWithoutAVersionIsRefused() throws Exception {
    change(
            login,
            "{\"name\": \"New Club\", \"groupType\": {\"name\": \"Club\"}, \"callsign\": \"W1TST\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("version"));
  }

  /** A custom type belongs to the User who typed it (A3.1 §5.5), but the Group keeps it. */
  @Test
  void AC2_anotherManagerKeepsTheTypeWithoutGettingOneOfTheirOwn() throws Exception {
    change(login, information("Test Club", "Youth", 0)).andExpect(status().isOk());
    AccountName other = addUser();
    testGroups.addManager(groupId, other);

    change(testLogin.signIn(other), information("New Club", "youth", 1))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.groupType").value("Youth"));
    assertThat(typeOwners()).containsExactly(manager.id());

    change(testLogin.signIn(other), information("New Club", "Typed", 2)).andExpect(status().isOk());
    assertThat(typeOwners()).containsExactlyInAnyOrder(manager.id(), other.id());
  }

  @Test
  void AC2_aTypeThatWasDeletedStaysUntilAnotherOneIsChosen() throws Exception {
    change(login, information("Test Club", "Youth", 0)).andExpect(status().isOk());
    jdbcTemplate.update("UPDATE group_type SET is_deleted = true WHERE name = 'Youth'");

    change(login, information("New Club", "Youth", 1))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.groupType").value("Youth"));

    assertThat(typeOwners()).hasSize(1);
  }

  /** Nothing of the refused change stays, also not its typed Group Type. */
  @Test
  void AC6_anOlderVersionIsRefused() throws Exception {
    change(login, information("First", "Club", 0)).andExpect(status().isOk());

    change(login, information("Second", "Typed", 0))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));

    getGroup().andExpect(jsonPath("$.name").value("First"));
    assertThat(typeOwners()).isEmpty();
  }

  @Test
  void AC6_ofTwoChangesAtOnceOneIsRefused() {
    List<Integer> answers =
        waitingRequests.sendAtOnce(
            () -> change(login, information("First", "Club", 0)),
            () -> change(login, information("Second", "Club", 0)));

    assertThat(answers).containsExactlyInAnyOrder(200, 409);
  }

  @Test
  void AC8_aManagerWhoWasRemovedMeanwhileChangesNothing() throws Exception {
    List<Integer> answers =
        waitingRequests.sendDuring(
            () -> jdbcTemplate.update("DELETE FROM group_manager WHERE user_id = ?", manager.id()),
            () -> change(login, information("New Club", "Club", 0)));

    assertThat(answers).containsExactly(404);
    assertThat(jdbcTemplate.queryForList("SELECT name FROM ncm_group", String.class))
        .containsExactly("Test Club");
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecorded() throws Exception {
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    change(cookie, information("New Club", "Club", 0)).andExpect(status().isOk());

    assertThat(testAdminActions.on(manager.id()))
        .containsExactly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsExactly("Group's information changed: " + groupId);
  }

  private ResultActions changeType(Cookie cookie, String groupType, long version) throws Exception {
    return change(
        cookie,
        """
        {"name": "Test Club", "groupType": %s, "callsign": "W1TST", "version": %d}
        """
            .formatted(groupType, version));
  }

  private static String chosen(UUID groupTypeId) {
    return "{\"id\": \"%s\"}".formatted(groupTypeId);
  }

  private static String information(String name, String groupType, long version) {
    return """
    {"name": "%s", "groupType": {"name": "%s"}, "callsign": "W1TST", "version": %d}
    """
        .formatted(name, groupType, version);
  }

  private ResultActions getGroup() throws Exception {
    return mockMvc.perform(get("/api/v1/groups/" + groupId).cookie(login));
  }

  private ResultActions change(Cookie cookie, String json) throws Exception {
    return mockMvc.perform(
        put("/api/v1/groups/" + groupId)
            .cookie(cookie)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json)
            .with(csrfToken()));
  }

  private List<UUID> typeOwners() {
    return jdbcTemplate.queryForList(
        "SELECT owner_id FROM group_type WHERE NOT is_default", UUID.class);
  }

  private AccountName addUser() {
    return testUsers.add(newAddress(), "password-for-tests");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
