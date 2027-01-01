package com.ncm.app.service.net;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** A manager changes the Net Templates of a Group (spec A3.4 AC2 to AC9). */
class NetTemplateServiceIntegrationTest extends IntegrationTest {

  private static final String WEEKLY = typed("Weekly");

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
  NetTemplateServiceIntegrationTest(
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
    manager = testUsers.add(newAddress(), "password-for-tests");
    login = testLogin.signIn(manager);
    groupId = testGroups.add("Test Club");
    testGroups.addManager(groupId, manager);
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  @Test
  void AC2_aNetTemplateIsSavedWithEverythingInItsOrder() throws Exception {
    UUID rollCallId = addRollCall(groupId);
    UUID band = testGroups.defaultId("band", "2m");

    create(
            login,
            content(
                " Weekly net ",
                WEEKLY,
                list(typed("40m"), chosen(band)),
                list(
                    frequency(chosen(band), " 146.520 "),
                    frequency(typed("80m"), "3.900", " 3.905 ")),
                rollCallId))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith(idOf("Weekly net").toString())))
        .andExpect(jsonPath("$.version").value(0));

    list()
        .andExpect(jsonPath("$[0].name").value("Weekly net"))
        .andExpect(jsonPath("$[0].defaultNetName").value("{group} {date}"))
        .andExpect(jsonPath("$[0].netType.name").value("Weekly"))
        .andExpect(jsonPath("$[0].bands[*].name", contains("40m", "2m")))
        .andExpect(jsonPath("$[0].frequencies[*].band.name", contains("2m", "80m")))
        .andExpect(jsonPath("$[0].frequencies[*].frequency", contains("146.520", "3.900")))
        .andExpect(jsonPath("$[0].frequencies[0].backupFrequency").isEmpty())
        .andExpect(jsonPath("$[0].frequencies[1].backupFrequency").value("3.905"))
        .andExpect(jsonPath("$[0].rollCallId").value(rollCallId.toString()))
        .andExpect(jsonPath("$[0].version").value(0));
  }

  /** The list and the answer must agree, or the next change would be refused. */
  @Test
  void AC2_everythingIsChanged() throws Exception {
    UUID id = add("first", list(typed("2m"), typed("40m")), frequency(typed("2m"), "146.520"));
    add("second", "[]");

    change(
            login,
            id,
            0,
            content(
                "third",
                typed("Training"),
                list(typed("40m"), typed("2m")),
                list(frequency(typed("40m"), "7.200"), frequency(typed("2m"), "146.520")),
                null))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.netType.name").value("Training"))
        .andExpect(jsonPath("$.bands[*].name", contains("40m", "2m")))
        .andExpect(jsonPath("$.version").value(1));

    list()
        .andExpect(jsonPath("$[*].name", contains("second", "third")))
        .andExpect(jsonPath("$[1].frequencies[*].frequency", contains("7.200", "146.520")))
        .andExpect(jsonPath("$[1].version").value(1));
  }

  @Test
  void AC3_anUnknownVariableIsRefusedWithTheAllowedOnes() throws Exception {
    create(login, content("New").replace("{date}", "{groupcall} {type} {freq} {date}"))
        .andExpect(status().isCreated());

    create(login, content("Wrong").replace("{date}", "{time}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("defaultNetName"))
        .andExpect(
            jsonPath("$.fieldErrors[0].message")
                .value(
                    "may only have these variables in braces:"
                        + " {group}, {groupcall}, {type}, {date}, {freq}"));
  }

  @Test
  void AC4_aTypedBandOrNetTypeIsSavedForThatUserOnly() throws Exception {
    create(
            login,
            content(
                "New",
                typed(" Field Day "),
                list(typed("Rptr 9"), typed("2M")),
                list(frequency(typed("rptr 9"), "1"), frequency(typed("Simplex"), "2")),
                null))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.bands[*].name", contains("Rptr 9", "2m")))
        .andExpect(jsonPath("$.frequencies[*].band.name", contains("Rptr 9", "Simplex")));
    create(login, content("Again", typed("field day"), list(typed("RPTR 9")), "[]", null))
        .andExpect(status().isCreated());

    choices("bands", login)
        .andExpect(jsonPath("$[0].name").value("Rptr 9"))
        .andExpect(jsonPath("$[1].name").value("Simplex"))
        .andExpect(jsonPath("$[2].name").value("FRS"));
    choices("net-types", login)
        .andExpect(jsonPath("$[0].name").value("Field Day"))
        .andExpect(jsonPath("$[0].isDefault").value(false))
        .andExpect(jsonPath("$[1].name").value("Check In"));
    Cookie other = testLogin.signIn(addUser());
    choices("bands", other).andExpect(jsonPath("$[*].name", not(hasItem("Rptr 9"))));
    choices("net-types", other).andExpect(jsonPath("$[*].name", not(hasItem("Field Day"))));
  }

  @Test
  void AC4_aRefusedNetTemplateLeavesNoTypedBandBehind() throws Exception {
    create(login, content("New", typed("Mine"), list(typed("Mine")), "[]", UUID.randomUUID()))
        .andExpect(status().isUnprocessableContent());
    create(login, content("New", chosen(UUID.randomUUID()), list(typed("Mine")), "[]", null))
        .andExpect(status().isUnprocessableContent());

    choices("bands", login).andExpect(jsonPath("$[0].name").value("FRS"));
  }

  @Test
  void AC4_theSameBandTwiceCountsOnce() throws Exception {
    UUID band = testGroups.defaultId("band", "2m");

    create(login, content("New", WEEKLY, list(typed("2m"), chosen(band), typed("2M")), "[]", null))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.bands[*].name", contains("2m")));
  }

  @Test
  void AC4_aUserHasAtMost200BandsOfTheirOwn() throws Exception {
    addOwnBands(199);

    create(login, content("New", WEEKLY, list(typed("Last"), typed("Mine 1")), "[]", null))
        .andExpect(status().isCreated());
    create(login, content("Old", WEEKLY, list(typed("last"), typed("2m")), "[]", null))
        .andExpect(status().isCreated());
    create(login, content("Late", WEEKLY, list(typed("One more")), "[]", null))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TOO_MANY_CUSTOM_ENTRIES"));
  }

  /** Each request waits for the names that the other one is saving. */
  @Test
  void AC4_twoGroupsAtOnceCannotExceedTheLimitOfBands() throws Exception {
    UUID otherGroupId = testGroups.add("Other Club");
    testGroups.addManager(otherGroupId, manager);
    addOwnBands(150);

    assertThat(
            waitingRequests.sendAtOnce(
                () -> createIn(groupId, newBands("First")),
                () -> createIn(otherGroupId, newBands("Second"))))
        .containsExactlyInAnyOrder(201, 422);
    assertThat(countOwnBands()).isEqualTo(200);
  }

  @Test
  void AC4_theSameNewBandsInTwoGroupsAtOnceAreSavedOnce() throws Exception {
    List<String> names = newBands("New");
    UUID otherGroupId = testGroups.add("Other Club");
    testGroups.addManager(otherGroupId, manager);

    assertThat(
            waitingRequests.sendAtOnce(
                () -> createIn(groupId, names), () -> createIn(otherGroupId, names.reversed())))
        .containsExactly(201, 201);
    assertThat(countOwnBands()).isEqualTo(50);
  }

  @Test
  void AC5_aFrequencyNeedsNoBandOfTheListAndNoBackup() throws Exception {
    create(login, content("New", WEEKLY, "[]", list(frequency(typed("2m"), "1", " ")), null))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.bands", hasSize(0)))
        .andExpect(jsonPath("$.frequencies[0].backupFrequency").isEmpty());
  }

  @Test
  void AC6_aRollCallIsChosenAndTakenAwayAgain() throws Exception {
    UUID id = add("first", "[]");
    UUID rollCallId = addRollCall(groupId);

    change(login, id, 0, content("first", WEEKLY, "[]", "[]", rollCallId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.rollCallId").value(rollCallId.toString()));
    change(login, id, 1, content("first"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.rollCallId").isEmpty());
  }

  @Test
  void AC8_aDeletedNetTemplateStaysInTheDatabaseOnly() throws Exception {
    UUID id = add("first", list(typed("2m")));

    remove(login, id, 0).andExpect(status().isNoContent());

    list().andExpect(jsonPath("$", hasSize(0)));
    remove(login, id, 1).andExpect(status().isNotFound());
    change(login, id, 1, content("late")).andExpect(status().isNotFound());
    assertThat(
            jdbcTemplate.queryForObject(
                """
                SELECT count(*) FROM net_template template
                JOIN net_template_band band ON band.net_template_id = template.id
                WHERE template.id = ? AND template.is_deleted
                """,
                Integer.class,
                id))
        .isEqualTo(1);
  }

  /** Whichever comes first, no Net Template may keep a deleted Roll Call. */
  @Test
  void AC8_noNetTemplateKeepsARollCallThatIsDeletedAtTheSameTime() throws Exception {
    UUID present = add("present", "[]");
    for (int round = 0; round < 5; round++) {
      UUID rollCallId = addRollCall(groupId);
      String wanted = content("new " + round, WEEKLY, "[]", "[]", rollCallId);
      long version = versionOf(present);

      List<Integer> answers =
          waitingRequests.sendAtOnce(
              () -> create(login, wanted),
              () -> send(delete(rollCallPath(rollCallId)).param("version", "0"), login),
              () -> change(login, present, version, wanted.replace("new", "present")));

      assertThat(answers.get(0)).isIn(201, 422);
      assertThat(answers.get(1)).isEqualTo(204);
      assertThat(answers.get(2)).isIn(200, 422);
      assertThat(
              jdbcTemplate.queryForObject(
                  "SELECT count(*) FROM net_template WHERE roll_call_id IS NOT NULL",
                  Integer.class))
          .isZero();
    }
  }

  /** Whoever still has the Net Template open must not bring the deleted Roll Call back. */
  @Test
  void AC8_AC9_anEditorThatWasOpenedBeforeTheRollCallWasDeletedIsRefused() throws Exception {
    UUID rollCallId = addRollCall(groupId);
    create(login, content("first", WEEKLY, "[]", "[]", rollCallId)).andExpect(status().isCreated());

    send(delete(rollCallPath(rollCallId)).param("version", "0"), login)
        .andExpect(status().isNoContent());

    change(login, idOf("first"), 0, content("first", WEEKLY, "[]", "[]", null))
        .andExpect(status().isConflict());
    list()
        .andExpect(jsonPath("$[0].rollCallId").isEmpty())
        .andExpect(jsonPath("$[0].version").value(1));
  }

  @Test
  void AC9_aRollCallOfAnotherGroupOrADeletedOneIsRefused() throws Exception {
    UUID otherGroup = testGroups.add("Other Club");
    testGroups.addManager(otherGroup, manager);
    UUID deleted = addRollCall(groupId);
    jdbcTemplate.update("UPDATE roll_call SET is_deleted = true WHERE id = ?", deleted);
    UUID id = add("first", "[]");

    for (UUID wrong : List.of(addRollCall(otherGroup), deleted, UUID.randomUUID())) {
      String content = content("New", WEEKLY, "[]", "[]", wrong);
      create(login, content)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("ROLL_CALL_UNKNOWN"));
      change(login, id, 0, content).andExpect(status().isUnprocessableContent());
    }
    list().andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].version").value(0));
  }

  @Test
  void AC9_aBandOrNetTypeOfAnotherUserIsRefusedUnlessTheGroupUsesIt() throws Exception {
    AccountName other = addUser();
    String band = chosen(testGroups.addCustom("band", "Theirs", other));
    String netType = chosen(testGroups.addCustom("net_type", "Theirs", other));
    UUID id = add("first", "[]");

    for (String wrong :
        List.of(
            content("New", WEEKLY, list(band), "[]", null),
            content("New", WEEKLY, "[]", list(frequency(band, "1")), null))) {
      create(login, wrong)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
      change(login, id, 0, wrong).andExpect(status().isUnprocessableContent());
    }
    create(login, content("New", netType, "[]", "[]", null))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("NET_TYPE_UNKNOWN"));

    testGroups.addManager(groupId, other);
    create(testLogin.signIn(other), content("Theirs", netType, list(band), "[]", null))
        .andExpect(status().isCreated());
    create(login, content("New", netType, list(band), list(frequency(band, "1")), null))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.netType.name").value("Theirs"))
        .andExpect(jsonPath("$.bands[0].name").value("Theirs"));
  }

  /** Only what the Group still has counts as used, in each of the three places. */
  @Test
  void AC9_aBandOfAnotherUserCanBeChosenFromEveryPlaceThatUsesIt() throws Exception {
    AccountName other = addUser();
    testGroups.addManager(groupId, other);
    Cookie theirs = testLogin.signIn(other);
    String listed = chosen(testGroups.addCustom("band", "Listed", other));
    String ofNet = chosen(testGroups.addCustom("band", "Of net", other));
    UUID ofGroup = testGroups.addCustom("band", "Of Group", other);
    create(theirs, content("Theirs", WEEKLY, list(listed), list(frequency(ofNet, "1")), null))
        .andExpect(status().isCreated());
    jdbcTemplate.update(
        "INSERT INTO group_frequency (id, group_id, band_id, frequency, position)"
            + " VALUES (gen_random_uuid(), ?, ?, '1', 0)",
        groupId,
        ofGroup);

    create(login, content("Mine", WEEKLY, list(listed, ofNet, chosen(ofGroup)), "[]", null))
        .andExpect(status().isCreated());
    remove(login, idOf("Mine"), 0).andExpect(status().isNoContent());
    remove(login, idOf("Theirs"), 0).andExpect(status().isNoContent());

    create(login, content("Late", WEEKLY, list(listed), "[]", null))
        .andExpect(status().isUnprocessableContent());
    create(login, content("Late", WEEKLY, list(chosen(ofGroup)), "[]", null))
        .andExpect(status().isCreated());
  }

  /** An Admin can remove a default entry (A3.7 AC5). */
  @Test
  void AC9_whatCannotBeChosenAnyMoreStaysWhereItIs() throws Exception {
    UUID band = testGroups.addCustom("band", "Gone", manager);
    UUID netType = testGroups.addCustom("net_type", "Gone", manager);
    String content =
        content(
            "first", chosen(netType), list(chosen(band)), list(frequency(chosen(band), "1")), null);
    create(login, content).andExpect(status().isCreated());
    UUID id = idOf("first");
    jdbcTemplate.update("UPDATE band SET is_deleted = true WHERE id = ?", band);
    jdbcTemplate.update("UPDATE net_type SET is_deleted = true WHERE id = ?", netType);

    change(login, id, 0, content)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.netType.name").value("Gone"))
        .andExpect(jsonPath("$.bands[0].name").value("Gone"));
    create(login, content).andExpect(status().isUnprocessableContent());
    create(login, content("New", chosen(netType), "[]", "[]", null))
        .andExpect(status().isUnprocessableContent());
  }

  @Test
  void AC9_anOlderVersionIsNeitherChangedNorDeleted() throws Exception {
    UUID id = add("first", "[]");
    change(login, id, 0, content("changed")).andExpect(status().isOk());

    change(login, id, 0, content("late"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));
    remove(login, id, 0).andExpect(status().isConflict());

    list().andExpect(jsonPath("$[0].name").value("changed"));
  }

  @Test
  void AC9_ofTwoChangesAtOnceOneIsRefused() throws Exception {
    UUID id = add("first", "[]");

    assertThat(
            waitingRequests.sendAtOnce(
                () -> change(login, id, 0, content("a")), () -> change(login, id, 0, content("b"))))
        .containsExactlyInAnyOrder(200, 409);
  }

  /** The User manages both Groups, so only the address is wrong. */
  @Test
  void AC9_aNetTemplateOfAnotherGroupIsNotFound() throws Exception {
    UUID id = add("first", "[]");
    UUID first = groupId;
    groupId = testGroups.add("Other Club");
    testGroups.addManager(groupId, manager);

    list().andExpect(jsonPath("$", hasSize(0)));
    change(login, id, 0, content("late"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("This Net Template doesn't exist any more."));
    remove(login, id, 0).andExpect(status().isNotFound());

    groupId = first;
    list().andExpect(jsonPath("$[0].name").value("first"));
  }

  @Test
  void AC2_aGroupHasAtMost50NetTemplatesAlsoWithTwoAddedAtOnce() throws Exception {
    jdbcTemplate.update(
        """
        INSERT INTO net_template (id, group_id, name, default_net_name, net_type_id, is_deleted)
        SELECT gen_random_uuid(), ?, 'many', 'Net', ?, number > 49
        FROM generate_series(1, 60) AS number
        """,
        groupId,
        testGroups.defaultId("net_type", "Weekly"));

    assertThat(
            waitingRequests.sendAtOnce(
                () -> create(login, content("a")), () -> create(login, content("b"))))
        .containsExactlyInAnyOrder(201, 422);
    create(login, content("c")).andExpect(jsonPath("$.code").value("TOO_MANY_NET_TEMPLATES"));
  }

  @ParameterizedTest
  @ValueSource(ints = {51, 20_000})
  void AC4_AC5_aListWithMoreThan50EntriesIsRefused(int count) throws Exception {
    String bands = Collections.nCopies(count, typed("2m")).toString();
    String frequencies = Collections.nCopies(count, frequency(typed("2m"), "1")).toString();

    create(login, content("New", WEEKLY, bands, "[]", null))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[*].field", contains("bands")));
    create(login, content("New", WEEKLY, "[]", frequencies, null))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[*].field", contains("frequencies")));
  }

  @Test
  void AC2_wrongOrMissingValuesAreRefused() throws Exception {
    UUID id = add("first", "[]");
    String both = "{\"id\": \"%s\", \"name\": \"2m\"}".formatted(UUID.randomUUID());

    for (String wrong :
        List.of(
            "{}",
            content(" "),
            content("x".repeat(101)),
            content("New").replace("{group} {date}", "x".repeat(201)),
            content("New").replace("{group} {date}", " "),
            content("New", "null", "[]", "[]", null),
            content("New", typed(" "), "[]", "[]", null),
            content("New", typed("x".repeat(51)), "[]", "[]", null),
            content("New", WEEKLY, list("{}"), "[]", null),
            content("New", WEEKLY, list("null"), "[]", null),
            content("New", WEEKLY, list(both), "[]", null),
            content("New", WEEKLY, "[]", list(frequency("null", "1")), null),
            content("New", WEEKLY, "[]", list(frequency(typed("2m"), " ")), null),
            content(
                "New", WEEKLY, "[]", list(frequency(typed("2m"), "1", "x".repeat(51))), null))) {
      create(login, wrong).andExpect(status().isBadRequest());
      change(login, id, 0, wrong).andExpect(status().isBadRequest());
    }
    send(put(path("/" + id)), login, content("New")).andExpect(status().isBadRequest());
    send(delete(path("/" + id)), login).andExpect(status().isBadRequest());
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecorded() throws Exception {
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    create(cookie, content("first")).andExpect(status().isCreated());
    UUID id = idOf("first");
    change(cookie, id, 0, content("changed")).andExpect(status().isOk());
    remove(cookie, id, 1).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(manager.id()))
        .hasSize(3)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsExactly(
            "Net Template created: " + id,
            "Net Template changed: " + id,
            "Net Template deleted: " + id);
  }

  private UUID add(String name, String bands, String... frequencies) throws Exception {
    create(login, content(name, WEEKLY, bands, list(frequencies), null))
        .andExpect(status().isCreated());
    return idOf(name);
  }

  private UUID addRollCall(UUID group) {
    UUID id = UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO roll_call (id, group_id, name) VALUES (?, ?, 'Members')", id, group);
    return id;
  }

  private ResultActions list() throws Exception {
    return send(get(path("")), login).andExpect(status().isOk());
  }

  private ResultActions choices(String kind, Cookie cookie) throws Exception {
    return send(get("/api/v1/" + kind), cookie).andExpect(status().isOk());
  }

  private ResultActions create(Cookie cookie, String json) throws Exception {
    return send(post(path("")), cookie, json);
  }

  /** Saves a Net Template with these Bands in one of the manager's Groups. */
  private ResultActions createIn(UUID group, List<String> bands) throws Exception {
    return send(
        post("/api/v1/groups/" + group + "/net-templates"),
        login,
        content("Net", WEEKLY, bands.toString(), "[]", null));
  }

  private static List<String> newBands(String name) {
    return IntStream.range(0, 50).mapToObj(number -> typed(name + " " + number)).toList();
  }

  private void addOwnBands(int count) {
    jdbcTemplate.update(
        """
        INSERT INTO band (id, name, is_default, owner_id)
        SELECT gen_random_uuid(), 'Mine ' || number, false, ? FROM generate_series(1, ?) AS number
        """,
        manager.id(),
        count);
  }

  private int countOwnBands() {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM band WHERE owner_id = ?", Integer.class, manager.id());
  }

  private ResultActions change(Cookie cookie, UUID id, long version, String json) throws Exception {
    return send(put(path("/" + id)).param("version", String.valueOf(version)), cookie, json);
  }

  private ResultActions remove(Cookie cookie, UUID id, long version) throws Exception {
    return send(delete(path("/" + id)).param("version", String.valueOf(version)), cookie);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie, String json)
      throws Exception {
    return send(request.contentType(MediaType.APPLICATION_JSON).content(json), cookie);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie)
      throws Exception {
    return mockMvc.perform(request.cookie(cookie).with(csrfToken()));
  }

  private String path(String rest) {
    return "/api/v1/groups/" + groupId + "/net-templates" + rest;
  }

  private String rollCallPath(UUID rollCallId) {
    return "/api/v1/groups/" + groupId + "/roll-calls/" + rollCallId;
  }

  private static String content(String name) {
    return content(name, WEEKLY, "[]", "[]", null);
  }

  private static String content(
      String name, String netType, String bands, String frequencies, UUID rollCallId) {
    return """
    {"name": "%s", "defaultNetName": "{group} {date}", "netType": %s, "bands": %s,
     "frequencies": %s, "rollCallId": %s}
    """
        .formatted(
            name,
            netType,
            bands,
            frequencies,
            rollCallId == null ? null : "\"" + rollCallId + "\"");
  }

  private static String typed(String name) {
    return "{\"name\": \"%s\"}".formatted(name);
  }

  private static String chosen(UUID id) {
    return "{\"id\": \"%s\"}".formatted(id);
  }

  private static String frequency(String band, String frequency) {
    return "{\"band\": %s, \"frequency\": \"%s\"}".formatted(band, frequency);
  }

  private static String frequency(String band, String frequency, String backup) {
    return "{\"band\": %s, \"frequency\": \"%s\", \"backupFrequency\": \"%s\"}"
        .formatted(band, frequency, backup);
  }

  private static String list(String... entries) {
    return Stream.of(entries).toList().toString();
  }

  private UUID idOf(String name) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM net_template WHERE name = ?", UUID.class, name);
  }

  private long versionOf(UUID id) {
    return jdbcTemplate.queryForObject(
        "SELECT version FROM net_template WHERE id = ?", Long.class, id);
  }

  private AccountName addUser() {
    return testUsers.add(newAddress(), "password-for-tests");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
