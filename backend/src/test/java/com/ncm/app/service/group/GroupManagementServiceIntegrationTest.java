package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.UserAccountService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Admins find all Groups and see everything about them (spec A3.7 AC1, AC3). */
class GroupManagementServiceIntegrationTest extends IntegrationTest {

  private static final String GROUPS = "/api/v1/admin/groups";

  private final MockMvc mockMvc;
  private final UserAccountService userAccountService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final JdbcTemplate jdbcTemplate;
  private final JsonMapper jsonMapper;
  private Cookie admin;

  @Autowired
  GroupManagementServiceIntegrationTest(
      MockMvc mockMvc,
      UserAccountService userAccountService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin,
      JdbcTemplate jdbcTemplate,
      JsonMapper jsonMapper) {
    this.mockMvc = mockMvc;
    this.userAccountService = userAccountService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.jdbcTemplate = jdbcTemplate;
    this.jsonMapper = jsonMapper;
  }

  @BeforeEach
  void logIn() throws Exception {
    admin =
        testLogin.signInWithCode(
            testAdmins.addWithCompletedSetup(
                UUID.randomUUID() + "@example.com", "password-for-tests"));
  }

  @AfterEach
  void deleteEverything() {
    testGroups.deleteAll();
    testStations.deleteAll();
    jdbcTemplate.update("DELETE FROM user_account WHERE email LIKE 'many%'");
  }

  @Test
  void AC1_everyGroupIsInTheListWithWhatAnAdminNeeds() throws Exception {
    UUID id = testGroups.add("Test Club");
    testGroups.addManager(id, addUser("first"));
    AccountName suspended = addUser("second");
    testGroups.addManager(id, suspended);
    testUsers.suspend(suspended);
    jdbcTemplate.update("UPDATE ncm_group SET date_added = '2026-05-04T03:02:01Z'");

    send(search("{\"text\": \"\"}"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"content": [{"id": "%s", "name": "Test Club", "callsign": "W1TST",
                      "groupType": "Club", "dateAdded": "2026-05-04T03:02:01Z",
                      "activeManagerCount": 1, "isDeleted": false}],
                     "page": {"size": 20, "number": 0, "totalElements": 1, "totalPages": 1}}
                    """
                        .formatted(id),
                    JsonCompareMode.STRICT));
  }

  @Test
  void AC1_aGroupIsFoundByPartOfItsNameOrCallsignIgnoringCapitals() throws Exception {
    testGroups.add("Skywarn North");
    testGroups.add("100% Radio_Club");
    jdbcTemplate.update("UPDATE ncm_group SET callsign = 'w0sky' WHERE name LIKE '100%'");

    assertThat(namesFor("wARN n")).containsExactly("Skywarn North");
    assertThat(namesFor("0SKY")).containsExactly("100% Radio_Club");
    assertThat(namesFor(" w0sky ")).containsExactly("100% Radio_Club");
    assertThat(namesFor("sky")).containsExactly("100% Radio_Club", "Skywarn North");
    assertThat(namesFor("%")).containsExactly("100% Radio_Club");
    assertThat(namesFor("_")).containsExactly("100% Radio_Club");
    assertThat(namesFor("nothing like this")).isEmpty();
  }

  @Test
  void AC1_aGroupIsFoundByItsManagers() throws Exception {
    AccountName manager = addUser("findme");
    addStation(manager, "K9XYZ");
    jdbcTemplate.update(
        "UPDATE station SET first_name = 'Ada', last_name = 'Example', changed_first_name = 'Addie'");
    testGroups.addManager(testGroups.add("Managed"), manager);
    testGroups.addManager(testGroups.add("Other"), addUser("other"));

    assertThat(namesFor("FindMe")).containsExactly("Managed");
    assertThat(namesFor("k9x")).containsExactly("Managed");
    assertThat(namesFor("addie exa")).containsExactly("Managed");
    assertThat(namesFor("ada example")).containsExactly("Managed");

    testUsers.suspend(manager);
    assertThat(namesFor("k9x")).containsExactly("Managed");
    testUsers.delete(manager);
    assertThat(namesFor("k9x")).isEmpty();
    assertThat(namesFor("findme")).isEmpty();
  }

  @Test
  void AC1_theListIsFilteredByTypeAndDeletedAndBothTogether() throws Exception {
    testGroups.add("Active club");
    testGroups.markDeleted(testGroups.add("Deleted club"));
    UUID custom = testGroups.add("Custom");
    jdbcTemplate.update(
        "UPDATE ncm_group SET group_type_id = ? WHERE id = ?",
        testGroups.addCustom("group_type", "Hiking", addUser("owner")),
        custom);

    assertThat(names("{\"text\": \"\"}")).hasSize(3);
    assertThat(names("{\"text\": \"\", \"groupType\": \"cLUB\"}"))
        .containsExactly("Active club", "Deleted club");
    assertThat(names("{\"text\": \"\", \"groupType\": \"Hiking\"}")).containsExactly("Custom");
    assertThat(names("{\"text\": \"\", \"isDeleted\": true}")).containsExactly("Deleted club");
    assertThat(names("{\"text\": \"\", \"isDeleted\": false, \"groupType\": \"Club\"}"))
        .containsExactly("Active club");
  }

  /** An active manager's account is neither deleted nor suspended. */
  @Test
  void AC1_theListIsFilteredByGroupsWithoutAnActiveManager() throws Exception {
    AccountName suspended = addUser("suspended");
    testUsers.suspend(suspended);
    AccountName deleted = addUser("deleted");
    testUsers.delete(deleted);
    UUID managed = testGroups.add("Managed");
    testGroups.addManager(managed, suspended);
    testGroups.addManager(managed, addUser("active"));
    testGroups.add("Without any");
    UUID blocked = testGroups.add("With blocked ones");
    testGroups.addManager(blocked, suspended);
    testGroups.addManager(blocked, deleted);

    assertThat(names("{\"text\": \"\", \"isWithoutActiveManager\": true}"))
        .containsExactly("With blocked ones", "Without any");
    assertThat(names("{\"text\": \"\", \"isWithoutActiveManager\": false}"))
        .containsExactly("Managed");
  }

  @Test
  void AC1_theFilterOffersTheTypesThatGroupsHaveEachOnce() throws Exception {
    AccountName user = addUser("owner");
    jdbcTemplate.update(
        "UPDATE ncm_group SET group_type_id = ? WHERE id = ?",
        testGroups.addCustom("group_type", "hiking", user),
        testGroups.add("A"));
    jdbcTemplate.update(
        "UPDATE ncm_group SET group_type_id = ? WHERE id = ?",
        testGroups.addCustom("group_type", "Hiking", addUser("another")),
        testGroups.add("B"));
    testGroups.addCustom("group_type", "Unused", user);
    testGroups.add("C");

    send(get(GROUPS + "/used-group-types"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0]").value("Club"));
  }

  @Test
  void AC1_theListIsSortedByTheAllowedFieldsOnly() throws Exception {
    testGroups.add("beta");
    testGroups.addManager(testGroups.add("Alpha"), addUser("one"));
    testGroups.add("Gamma");

    assertThat(names("{\"text\": \"\"}", "sort", "name,desc"))
        .containsExactly("Gamma", "beta", "Alpha");
    assertThat(names("{\"text\": \"\"}", "sort", "activeManagerCount,desc").getFirst())
        .isEqualTo("Alpha");
    for (String field : List.of("callsign", "groupType", "dateAdded")) {
      assertThat(names("{\"text\": \"\"}", "sort", field)).hasSize(3);
    }
    send(search("{\"text\": \"\"}").param("sort", "email"))
        .andExpect(status().is(422))
        .andExpect(jsonPath("$.code").value("SORT_UNKNOWN"));
  }

  /** All have the same name, so only the order of the rows themselves keeps the pages apart. */
  @Test
  void AC1_noGroupIsOnTwoPagesOrOnNone() throws Exception {
    for (int count = 0; count < 25; count++) {
      testGroups.add("Same name");
    }

    List<String> ids = new ArrayList<>();
    for (String page : List.of("0", "1", "2")) {
      contentOf(
              search("{\"text\": \"\"}")
                  .param("size", "10")
                  .param("page", page)
                  .param("sort", "name"))
          .forEach(group -> ids.add(group.get("id").asString()));
    }

    assertThat(ids).hasSize(25).doesNotHaveDuplicates().isSorted();
  }

  @Test
  void AC1_withThousandsOfGroupsTheListIsQuick() throws Exception {
    addManyGroups();
    countRowsForPlanning();
    namesFor("warm up");

    for (String body :
        List.of(
            "{\"text\": \"\"}",
            "{\"text\": \"user 4999@\"}",
            "{\"text\": \"k4999\", \"isWithoutActiveManager\": false}",
            "{\"text\": \"\", \"isWithoutActiveManager\": true}")) {
      long start = System.nanoTime();
      names(body, "sort", "activeManagerCount");
      assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(1));
    }
  }

  @Test
  void AC3_anAdminSeesEverythingOfAGroupAlsoOfADeletedOne() throws Exception {
    UUID id = testGroups.add("Test Club");
    AccountName manager = addUser("manager");
    addStation(manager, "W1ABC");
    testGroups.addManager(id, manager);
    addContent(id, manager);
    testGroups.markDeleted(id);

    send(get(path(id, "")))
        .andExpect(jsonPath("$.description").value("About us"))
        .andExpect(jsonPath("$.website").value("https://example.com"))
        .andExpect(jsonPath("$.frequencies[0].frequency").value("146.520"))
        .andExpect(jsonPath("$.logoVersion").isNotEmpty())
        .andExpect(jsonPath("$.isDeleted").value(true));
    send(get(path(id, "/logo")))
        .andExpect(content().contentType(MediaType.IMAGE_PNG))
        .andExpect(content().bytes(new byte[] {1}));
    send(get(path(id, "/preambles"))).andExpect(jsonPath("$[*].name").value(contains("Hello")));
    send(get(path(id, "/closings"))).andExpect(jsonPath("$[*].name").value(contains("Bye")));
    send(get(path(id, "/roll-calls"))).andExpect(jsonPath("$[*].name").value(contains("Regulars")));
    send(get(path(id, "/net-templates")))
        .andExpect(jsonPath("$[*].name").value(contains("Monday")));
    send(get(path(id, "/managers")))
        .andExpect(jsonPath("$[0].callsign").value("W1ABC"))
        .andExpect(jsonPath("$[0].email").value(userAccountService.getEmail(manager)))
        .andExpect(jsonPath("$[0].isSuspended").value(false));
    send(get(path(id, "/manager-invitations"))).andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void AC3_aSuspendedManagerIsMarkedAndADeletedOneIsNotShown() throws Exception {
    UUID id = testGroups.add("Test Club");
    AccountName suspended = addUser("suspended");
    testGroups.addManager(id, suspended);
    testUsers.suspend(suspended);
    AccountName deleted = addUser("deleted");
    testGroups.addManager(id, deleted);
    testUsers.delete(deleted);

    send(get(path(id, "/managers")))
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].isSuspended").value(true));
  }

  private void addContent(UUID id, AccountName manager) {
    jdbcTemplate.update(
        "UPDATE ncm_group SET description = 'About us', website = 'https://example.com'");
    jdbcTemplate.update("INSERT INTO group_logo (group_id, image) VALUES (?, '\\x01')", id);
    jdbcTemplate.update(
        "INSERT INTO group_frequency (id, group_id, band_id, frequency, position)"
            + " VALUES (gen_random_uuid(), ?, ?, '146.520', 0)",
        id,
        testGroups.defaultId("band", "2m"));
    addText("group_preamble", "Hello", id, manager);
    addText("group_closing", "Bye", id, manager);
    jdbcTemplate.update(
        "INSERT INTO roll_call (id, group_id, name) VALUES (gen_random_uuid(), ?, 'Regulars')", id);
    jdbcTemplate.update(
        "INSERT INTO net_template (id, group_id, name, default_net_name, net_type_id)"
            + " VALUES (gen_random_uuid(), ?, 'Monday', 'Monday', ?)",
        id,
        testGroups.defaultId("net_type", "Weekly"));
  }

  private void addText(String table, String name, UUID groupId, AccountName user) {
    jdbcTemplate.update(
        "INSERT INTO "
            + table
            + " (id, group_id, name, text, added_by_user_id, date_added)"
            + " VALUES (gen_random_uuid(), ?, ?, '<p>A</p>', ?, now())",
        groupId,
        name,
        user.id());
  }

  /** 5,000 Groups with three managers each, who all have a Station. */
  private void addManyGroups() {
    jdbcTemplate.update(
        """
        INSERT INTO station
          (id, callsign, license_type, country, date_created, license_hash, address_hash, version)
        SELECT 9000000000 + n, 'K' || n, 'AMATEUR', 'US', now(), '', '', 0
        FROM generate_series(1, 5000) n
        """);
    jdbcTemplate.update(
        """
        INSERT INTO user_account (id, email, password_hash, ham_station_id)
        SELECT gen_random_uuid(), 'many user ' || n || '@example.com', '', 9000000000 + n
        FROM generate_series(1, 5000) n
        """);
    jdbcTemplate.update(
        """
        INSERT INTO ncm_group (id, name, group_type_id, callsign, date_added)
        SELECT gen_random_uuid(), 'Group ' || n, ?, 'W' || n, now() FROM generate_series(1, 5000) n
        """,
        testGroups.defaultId("group_type", "Club"));
    jdbcTemplate.update(
        """
        INSERT INTO group_manager (id, group_id, user_id, date_added)
        SELECT gen_random_uuid(), grp.id, account.id, now()
        FROM (SELECT id, row_number() OVER () AS n FROM ncm_group) grp
        JOIN (SELECT id, row_number() OVER () AS n FROM user_account WHERE email LIKE 'many%') account
          ON account.n % 1667 = grp.n % 1667
        """);
  }

  private AccountName addUser(String name) {
    return testUsers.add(name + "-" + UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private void addStation(AccountName user, String callsign) {
    jdbcTemplate.update(
        "UPDATE user_account SET ham_station_id = ? WHERE id = ?",
        testStations.add(callsign),
        user.id());
  }

  private static String path(UUID groupId, String rest) {
    return GROUPS + "/" + groupId + rest;
  }

  private static MockHttpServletRequestBuilder search(String body) {
    return post(GROUPS + "/search").contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private List<String> namesFor(String text) throws Exception {
    return names(jsonMapper.writeValueAsString(Map.of("text", text)));
  }

  private List<String> names(String body) throws Exception {
    return names(body, "sort", "name");
  }

  private List<String> names(String body, String parameter, String value) throws Exception {
    List<String> names = new ArrayList<>();
    contentOf(search(body).param(parameter, value))
        .forEach(group -> names.add(group.get("name").asString()));
    return names;
  }

  private JsonNode contentOf(MockHttpServletRequestBuilder request) throws Exception {
    String body =
        send(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    return jsonMapper.readTree(body).get("content");
  }

  private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
    return mockMvc.perform(request.cookie(admin).with(csrfToken()));
  }
}
