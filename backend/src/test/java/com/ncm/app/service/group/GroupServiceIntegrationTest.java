package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.support.TransactionTemplate;

/** A User creates Groups and sees their own (spec A3.2). */
@ExtendWith(OutputCaptureExtension.class)
class GroupServiceIntegrationTest extends IntegrationTest {

  private static final String GROUPS = "/api/v1/groups";
  private static final String SMALLEST =
      "{\"name\": \"%s\", \"groupType\": \"%s\", \"callsign\": \"W1TST\", \"frequencies\": []}";

  private final MockMvc mockMvc;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private AccountName user;
  private Cookie login;

  @Autowired
  GroupServiceIntegrationTest(
      MockMvc mockMvc,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void logInAUser() throws Exception {
    user = addUser();
    login = testLogin.signIn(user);
  }

  @AfterEach
  void deleteEverything() {
    testGroups.deleteAll();
    testStations.deleteAll();
    jdbcTemplate.update("DELETE FROM band WHERE NOT is_default");
  }

  @Test
  void AC3_aGroupIsSavedWithAllItsInformationAndItsCreatorAsManager() throws Exception {
    UUID first = testGroups.defaultId("band", "2m");
    UUID second = testGroups.defaultId("band", "40m");

    String json =
        create(
                login,
                """
                {"name": " Test Club ", "groupType": "Club", "callsign": " W1TST ",
                 "website": "https://example.com/club", "description": "First line\\nSecond line",
                 "frequencies": [
                   {"bandId": "%s", "frequency": " 146.520 MHz ", "backupFrequency": "146.550"},
                   {"bandId": "%s", "frequency": "7.200 MHz", "backupFrequency": " "}]}
                """
                    .formatted(first, second))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Test Club"))
            .andExpect(jsonPath("$.groupType").value("Club"))
            .andExpect(jsonPath("$.callsign").value("W1TST"))
            .andExpect(jsonPath("$.website").value("https://example.com/club"))
            .andExpect(jsonPath("$.description").value("First line\nSecond line"))
            .andExpect(jsonPath("$.frequencies[*].bandName").value(contains("2m", "40m")))
            .andExpect(jsonPath("$.frequencies[0].frequency").value("146.520 MHz"))
            .andExpect(jsonPath("$.frequencies[0].backupFrequency").value("146.550"))
            .andExpect(jsonPath("$.frequencies[1].backupFrequency").isEmpty())
            .andReturn()
            .getResponse()
            .getContentAsString();

    UUID id = UUID.fromString(JsonPath.read(json, "$.id"));
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT frequency FROM group_frequency WHERE group_id = ? ORDER BY position",
                String.class,
                id))
        .containsExactly("146.520 MHz", "7.200 MHz");
    assertThat(
            jdbcTemplate.queryForMap(
                "SELECT user_id, added_by_user_id FROM group_manager WHERE group_id = ?", id))
        .containsEntry("user_id", user.id())
        .containsEntry("added_by_user_id", user.id());
  }

  @Test
  void AC3_onlyNameTypeAndCallsignAreRequired() throws Exception {
    String location =
        create(login, SMALLEST.formatted("Test Club", "Club"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.website").isEmpty())
            .andExpect(jsonPath("$.frequencies").isEmpty())
            .andReturn()
            .getResponse()
            .getHeader("Location");

    assertThat(location).isEqualTo(GROUPS + "/" + groupIds().getFirst());
  }

  /** Nothing of the Group stays, also not its typed Group Type. */
  @Test
  void AC3_aBandThatTheUserCannotChooseIsRefusedAndNothingIsSaved() throws Exception {
    UUID bandOfAnother = addBand(addUser());
    UUID unknown = UUID.randomUUID();

    for (UUID bandId : List.of(bandOfAnother, unknown)) {
      create(
              login,
              """
              {"name": "Test Club", "groupType": "Typed", "callsign": "W1TST",
               "frequencies": [{"bandId": "%s", "frequency": "146.520"}]}
              """
                  .formatted(bandId))
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
    }

    assertThat(groupIds()).isEmpty();
    assertThat(typedGroupTypes()).isEmpty();
  }

  @Test
  void AC2_theListHasOnlyTheGroupsThatTheUserManagesNow() throws Exception {
    create(login, SMALLEST.formatted("zebra", "Club"));
    create(login, SMALLEST.formatted("Alpha", "Club"));
    testGroups.addManager(testGroups.add("Of another"), addUser());
    UUID deleted = testGroups.add("Deleted");
    testGroups.addManager(deleted, user);
    testGroups.markDeleted(deleted);

    mockMvc
        .perform(get(GROUPS).cookie(login))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].name").value(contains("Alpha", "zebra")))
        .andExpect(jsonPath("$[0].callsign").value("W1TST"))
        .andExpect(header().string("Cache-Control", containsString("no-store")));
  }

  @Test
  void AC2_onlyALoggedInUserReachesGroups() throws Exception {
    Cookie station = testStations.signInTemporarily("VISITOR");
    Cookie admin = testLogin.signInWithCode(addAdmin());

    for (String path :
        List.of(GROUPS, "/api/v1/group-types", "/api/v1/net-types", "/api/v1/bands")) {
      mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
      mockMvc.perform(get(path).cookie(station)).andExpect(status().isUnauthorized());
      mockMvc.perform(get(path).cookie(admin)).andExpect(status().isForbidden());
    }
    create(station, SMALLEST.formatted("Test Club", "Club")).andExpect(status().isUnauthorized());
    create(admin, SMALLEST.formatted("Test Club", "Club")).andExpect(status().isForbidden());
    assertThat(groupIds()).isEmpty();
  }

  @Test
  void AC5_ownTypesComeFirstAndThoseOfOthersAreNotShown() throws Exception {
    create(login, SMALLEST.formatted("One", "Youth"));
    create(testLogin.signIn(addUser()), SMALLEST.formatted("Two", "Secret"));

    mockMvc
        .perform(get("/api/v1/group-types").cookie(login))
        .andExpect(jsonPath("$.length()").value(9))
        .andExpect(jsonPath("$[0].name").value("Youth"))
        .andExpect(jsonPath("$[0].isDefault").value(false))
        .andExpect(jsonPath("$[1].name").value("ARES/RACES"))
        .andExpect(jsonPath("$[1].isDefault").value(true))
        .andExpect(jsonPath("$[*].name").value(not(hasItem("Secret"))));
  }

  @Test
  void AC5_aTypedNameThatExistsIsUsedAgainWhateverItsCapitals() throws Exception {
    create(login, SMALLEST.formatted("One", " Youth ")).andExpect(groupType("Youth"));
    create(login, SMALLEST.formatted("Two", "YOUTH")).andExpect(groupType("Youth"));
    create(login, SMALLEST.formatted("Three", "club")).andExpect(groupType("Club"));
    assertThat(typedGroupTypes()).containsExactly("Youth");

    create(testLogin.signIn(addUser()), SMALLEST.formatted("Four", "youth"))
        .andExpect(groupType("youth"));
    assertThat(typedGroupTypes()).containsExactlyInAnyOrder("Youth", "youth");
  }

  /** The test holds both back just before they save the same new name. */
  @Test
  void AC5_twoGroupsWithTheSameNewTypeAtOnceSaveItOnce() {
    List<CompletableFuture<Integer>> answers =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.execute("LOCK TABLE group_type IN SHARE MODE");
          List<CompletableFuture<Integer>> started =
              IntStream.range(0, 2)
                  .mapToObj(number -> CompletableFuture.supplyAsync(() -> statusOfNewGroup()))
                  .toList();
          testStations.awaitWaitingLocks(2);
          return started;
        });

    assertThat(answers).extracting(CompletableFuture::join).containsOnly(201);
    assertThat(typedGroupTypes()).containsExactly("Youth");
    assertThat(groupIds()).hasSize(2);
  }

  @Test
  void AC5_bandsAreOfferedInTheirOrderWithTheOwnOnesFirst() throws Exception {
    addBand(addUser());
    addBand(user);

    mockMvc
        .perform(get("/api/v1/bands").cookie(login))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(23))
        .andExpect(jsonPath("$[0].isDefault").value(false))
        .andExpect(jsonPath("$[1].name").value("FRS"));
  }

  @Test
  void AC6_aCallsignMayHaveAnyForm() throws Exception {
    create(
            login,
            """
            {"name": "Test Club", "groupType": "Club", "callsign": "Küste/7 (club)",
             "frequencies": []}
            """)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.callsign").value("Küste/7 (club)"));
  }

  @ParameterizedTest
  @CsvSource({
    "name, ''",
    "name, \\u2003",
    "name, Test\\u0000Club",
    "name, Test\\nClub",
    "groupType, ' '",
    "callsign, 123456789012345678901",
    "website, javascript:alert(1)",
    "website, example.com",
    "description, a\\u0000b",
  })
  void AC3_wrongValuesAreRefusedBeforeTheDatabaseSeesThem(String field, String value)
      throws Exception {
    String json =
        """
        {"name": "Test Club", "groupType": "Club", "callsign": "W1TST", "website": "",
         "description": "", "frequencies": [], "%s": "%s"}
        """
            .formatted(field, value);

    create(login, json)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
  }

  /** The names and the callsign are in none of NCM's lines, and the Group is in only one. */
  @Test
  void AC13_aNewGroupIsInTheActivityLogWithIdsOnly(CapturedOutput log) throws Exception {
    create(login, SMALLEST.formatted("Secret Club", "Secret Type")).andExpect(status().isCreated());

    assertThat(log)
        .containsOnlyOnce("Group %s created by User %s".formatted(groupIds().getFirst(), user.id()))
        .doesNotContain("Secret Club", "Secret Type", "W1TST");
  }

  @Test
  void A27_AC12_anAdminWhoCreatesAGroupForAUserIsRecorded() throws Exception {
    AccountName admin = addAdmin();
    Cookie cookie = testLogin.impersonate(admin, user, Duration.ZERO, Duration.ZERO);

    create(cookie, SMALLEST.formatted("Test Club", "Club")).andExpect(status().isCreated());

    assertThat(testAdminActions.on(user.id()))
        .containsExactly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT detail FROM admin_action WHERE subject_id = ?",
                String.class,
                user.id().toString()))
        .isEqualTo("Group created: " + groupIds().getFirst());
  }

  private int statusOfNewGroup() {
    try {
      return create(login, SMALLEST.formatted("Test Club", "Youth"))
          .andReturn()
          .getResponse()
          .getStatus();
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  private ResultActions create(Cookie cookie, String json) throws Exception {
    return mockMvc.perform(
        post(GROUPS)
            .cookie(cookie)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json)
            .with(csrfToken()));
  }

  private static ResultMatcher groupType(String name) {
    return jsonPath("$.groupType").value(name);
  }

  private List<UUID> groupIds() {
    return jdbcTemplate.queryForList("SELECT id FROM ncm_group", UUID.class);
  }

  private List<String> typedGroupTypes() {
    return jdbcTemplate.queryForList(
        "SELECT name FROM group_type WHERE NOT is_default", String.class);
  }

  private UUID addBand(AccountName owner) {
    return jdbcTemplate.queryForObject(
        "INSERT INTO band (id, name, is_default, owner_id)"
            + " VALUES (gen_random_uuid(), 'Own band', false, ?) RETURNING id",
        UUID.class,
        owner.id());
  }

  private AccountName addAdmin() {
    return testAdmins.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }
}
