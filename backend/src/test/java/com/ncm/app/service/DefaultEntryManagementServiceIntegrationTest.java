package com.ncm.app.service;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static com.ncm.WaitingRequests.statusOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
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
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.net.BandRepository;
import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/** Admins manage the default Group Types, Net Types and Bands (spec A3.7 AC5, AC6). */
class DefaultEntryManagementServiceIntegrationTest extends IntegrationTest {

  private static final String ENTRIES = "/api/v1/admin/default-entries";
  private static final List<String> TABLES = List.of("group_type", "net_type", "band");

  private final MockMvc mockMvc;
  private final BandRepository bandRepository;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private final Map<String, Integer> lastPositions = new HashMap<>();
  private AccountName admin;
  private Cookie login;
  private AccountName user;
  private Cookie userLogin;
  private UUID groupId;

  @Autowired
  DefaultEntryManagementServiceIntegrationTest(
      MockMvc mockMvc,
      BandRepository bandRepository,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.bandRepository = bandRepository;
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
  void addGroupAndLogIn() throws Exception {
    for (String table : TABLES) {
      lastPositions.put(
          table, jdbcTemplate.queryForObject("SELECT max(position) FROM " + table, Integer.class));
    }
    admin = testAdmins.addWithCompletedSetup(newAddress(), "password-for-tests");
    login = testLogin.signInWithCode(admin);
    user = testUsers.add(newAddress(), "password-for-tests");
    userLogin = testLogin.signIn(user);
    groupId = testGroups.add("Test Club");
    testGroups.addManager(groupId, user);
  }

  /** The tests change only default entries that they added. */
  @AfterEach
  void deleteEverything() {
    testGroups.deleteAll();
    lastPositions.forEach(
        (table, last) -> jdbcTemplate.update("DELETE FROM " + table + " WHERE position > ?", last));
  }

  @ParameterizedTest
  @CsvSource({
    "GROUP_TYPE, Group Type, /api/v1/group-types",
    "NET_TYPE, Net Type, /api/v1/net-types",
    "BAND, Band, /api/v1/bands"
  })
  void AC5_AC6_aDefaultEntryIsAddedAtTheEndRenamedAndRemoved(
      String kind, String label, String choices) throws Exception {
    add(kind, " Sky ")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("Sky"))
        .andExpect(jsonPath("$.version").value(0));
    UUID id = idOf(kind, "Sky");
    send(list(kind)).andExpect(jsonPath("$[-1:].id").value(id.toString()));
    send(get(choices), userLogin)
        .andExpect(jsonPath("$[-1:].name").value("Sky"))
        .andExpect(jsonPath("$[-1:].isDefault").value(true));

    rename(kind, id, 0, "Sky Two")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Sky Two"))
        .andExpect(jsonPath("$.version").value(1));
    send(get(choices), userLogin).andExpect(jsonPath("$[-1:].name").value("Sky Two"));

    remove(kind, id, 0).andExpect(status().isConflict());
    remove(kind, id, 1).andExpect(status().isNoContent());
    send(list(kind)).andExpect(jsonPath("$[*].name").value(not(hasItem("Sky Two"))));
    send(get(choices), userLogin).andExpect(jsonPath("$[*].name").value(not(hasItem("Sky Two"))));
    remove(kind, id, 2).andExpect(status().isNotFound());
    rename(kind, id, 2, "Again").andExpect(status().isNotFound());

    assertThat(testAdminActions.on(id))
        .containsExactly(
            by(admin, "DEFAULT_ENTRY_ADDED"),
            by(admin, "DEFAULT_ENTRY_RENAMED"),
            by(admin, "DEFAULT_ENTRY_REMOVED"));
    assertThat(testAdminActions.detailsOn(id)).containsExactly(label, label, label);
  }

  @Test
  void AC5_aNameOfAnotherDefaultEntryIsRefusedAndThatOfARemovedOneIsFree() throws Exception {
    add("BAND", "2M")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("DEFAULT_ENTRY_EXISTS"))
        .andExpect(jsonPath("$.detail").value("There is already a default Band with this name."));
    add("BAND", "4m").andExpect(status().isCreated());
    UUID id = idOf("BAND", "4m");

    rename("BAND", id, 0, "70CM").andExpect(status().isUnprocessableContent());
    rename("BAND", id, 0, "4M").andExpect(status().isOk());
    remove("BAND", id, 1).andExpect(status().isNoContent());

    add("BAND", "4m").andExpect(status().isCreated());
    add("BAND", " ").andExpect(status().isBadRequest());
    add("BAND", "x".repeat(51)).andExpect(status().isBadRequest());
  }

  @Test
  void AC5_aChangeByAnotherAdminIsNeverOverwritten() throws Exception {
    add("BAND", "4m");
    UUID id = idOf("BAND", "4m");
    rename("BAND", id, 0, "4 m").andExpect(status().isOk());

    rename("BAND", id, 0, "Four").andExpect(status().isConflict());

    send(list("BAND")).andExpect(jsonPath("$[-1:].name").value("4 m"));
  }

  @Test
  void AC5_aRemovedEntryStaysWhereItIsUsedAndThePageIsToldSo() throws Exception {
    useNewEntriesEverywhere();
    remove("GROUP_TYPE", idOf("GROUP_TYPE", "Sky"), 0).andExpect(status().isNoContent());
    remove("NET_TYPE", idOf("NET_TYPE", "Sky"), 0).andExpect(status().isNoContent());
    remove("BAND", idOf("BAND", "Sky"), 0).andExpect(status().isNoContent());

    send(get(group("")), userLogin)
        .andExpect(jsonPath("$.groupType").value("Sky"))
        .andExpect(jsonPath("$.frequencies[*].bandName").value(contains("Sky", "2m")))
        .andExpect(jsonPath("$.frequencies[*].isBandRemoved").value(contains(true, false)));
    send(get(group("/net-templates")), userLogin)
        .andExpect(jsonPath("$[0].netType.name").value("Sky"))
        .andExpect(jsonPath("$[0].netType.isRemoved").value(true))
        .andExpect(jsonPath("$[0].bands[*].isRemoved").value(contains(true, false)))
        .andExpect(jsonPath("$[0].frequencies[0].band.isRemoved").value(true));
  }

  @Test
  void AC5_aRemovedEntryCannotBeChosenAnyMoreAlsoIfTheGroupUsesItElsewhere() throws Exception {
    useNewEntriesEverywhere();
    UUID band = idOf("BAND", "Sky");
    UUID netType = idOf("NET_TYPE", "Sky");
    remove("BAND", band, 0).andExpect(status().isNoContent());
    remove("NET_TYPE", netType, 0).andExpect(status().isNoContent());

    send(
            json(
                post(group("/frequencies")),
                "{\"bandId\": \"%s\", \"frequency\": \"1\"}".formatted(band)),
            userLogin)
        .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
    send(json(
            post("/api/v1/admin/groups/" + groupId + "/frequencies"),
            "{\"bandId\": \"%s\", \"frequency\": \"1\"}".formatted(band)))
        .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
    addNetTemplate(netType, testGroups.defaultId("band", "2m"))
        .andExpect(jsonPath("$.code").value("NET_TYPE_UNKNOWN"));
    addNetTemplate(testGroups.defaultId("net_type", "Weekly"), band)
        .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
  }

  @Test
  void AC5_aNewNameIsShownWhereTheEntryIsUsed() throws Exception {
    useNewEntriesEverywhere();

    rename("GROUP_TYPE", idOf("GROUP_TYPE", "Sky"), 0, "Cloud").andExpect(status().isOk());

    send(get(group("")), userLogin).andExpect(jsonPath("$.groupType").value("Cloud"));
  }

  /** Whoever had a page open sends the IDs that it was loaded with. */
  @Test
  void AC5_whatIsNotTouchedStaysTheSameEntryIfAnAdminRenamesOrRemovesItMeanwhile()
      throws Exception {
    useNewEntriesEverywhere();
    List<String> used = usedEntries();
    for (String kind : List.of("GROUP_TYPE", "NET_TYPE", "BAND")) {
      rename(kind, idOf(kind, "Sky"), 0, "Cloud").andExpect(status().isOk());
    }
    saveEverythingUntouched(0);
    assertThat(usedEntries()).isEqualTo(used);
    send(get(group("")), userLogin).andExpect(jsonPath("$.groupType").value("Cloud"));

    for (String kind : List.of("GROUP_TYPE", "NET_TYPE", "BAND")) {
      remove(kind, idOf(kind, "Cloud"), 1).andExpect(status().isNoContent());
    }
    saveEverythingUntouched(1);
    assertThat(usedEntries()).isEqualTo(used);
    for (String table : TABLES) {
      assertThat(jdbcTemplate.queryForList("SELECT id FROM " + table + " WHERE NOT is_default"))
          .isEmpty();
    }
  }

  /** Custom entries are the business of the User who typed them. */
  @Test
  void AC5_anAdminCannotChangeACustomEntry() throws Exception {
    UUID custom = testGroups.addCustom("band", "Packet", user);

    rename("BAND", custom, 0, "Mine").andExpect(status().isNotFound());
    remove("BAND", custom, 0).andExpect(status().isNotFound());
    send(list("BAND")).andExpect(jsonPath("$[*].name").value(not(hasItem("Packet"))));
  }

  /** Otherwise the User would see two entries with one name. */
  @Test
  void AC5_aUserWithAnOwnEntryOfThatNameKeepsItAndSeesOnlyThatOne() throws Exception {
    UUID own = testGroups.addCustom("band", "packet", user);

    add("BAND", "Packet").andExpect(status().isCreated());

    send(get("/api/v1/bands"), userLogin)
        .andExpect(jsonPath("$[0].id").value(own.toString()))
        .andExpect(jsonPath("$[*].name").value(not(hasItem("Packet"))));
    Cookie other = testLogin.signIn(testUsers.add(newAddress(), "password-for-tests"));
    send(get("/api/v1/bands"), other).andExpect(jsonPath("$[*].name").value(hasItem("Packet")));
  }

  @Test
  void AC5_twoAdminsAtOnceAddANameOnceAndDifferentNamesBoth() throws Exception {
    assertThat(addAtOnce("Packet", "packet")).containsExactlyInAnyOrder(201, 422);
    assertThat(addAtOnce("4m", "5m")).containsExactly(201, 201);
  }

  /** Both wait for the lock that every change of the default entries takes. */
  private List<Integer> addAtOnce(String... names) {
    List<CompletableFuture<Integer>> started =
        transactionTemplate.execute(transaction -> {
          bandRepository.lockDefaults("BAND");
          List<CompletableFuture<Integer>> waiting =
              Stream.of(names)
                  .map(name ->
                      CompletableFuture.supplyAsync(() -> statusOf(() -> add("BAND", name))))
                  .toList();
          testStations.awaitWaitingLocks(names.length);
          return waiting;
        });
    return started.stream().map(CompletableFuture::join).toList();
  }

  /** The Group has the new type, a frequency and a Net Template with the new Band and Net Type. */
  private void useNewEntriesEverywhere() throws Exception {
    for (String kind : List.of("GROUP_TYPE", "NET_TYPE", "BAND")) {
      add(kind, "Sky").andExpect(status().isCreated());
    }
    UUID band = idOf("BAND", "Sky");
    jdbcTemplate.update("UPDATE ncm_group SET group_type_id = ?", idOf("GROUP_TYPE", "Sky"));
    for (UUID used : List.of(band, testGroups.defaultId("band", "2m"))) {
      send(
              json(
                  post(group("/frequencies")),
                  "{\"bandId\": \"%s\", \"frequency\": \"1\"}".formatted(used)),
              userLogin)
          .andExpect(status().isCreated());
    }
    addNetTemplate(idOf("NET_TYPE", "Sky"), band, testGroups.defaultId("band", "2m"))
        .andExpect(status().isCreated());
  }

  /** As a manager and as an Admin. Only the names of the Group and of the Net Template change. */
  private void saveEverythingUntouched(int round) throws Exception {
    UUID type = savedId("SELECT group_type_id FROM ncm_group");
    UUID netType = savedId("SELECT net_type_id FROM net_template");
    UUID band = savedId("SELECT band_id FROM group_frequency WHERE position = 0");
    UUID frequency = savedId("SELECT id FROM group_frequency WHERE position = 0");
    String information = "{\"name\": \"%s\", \"callsign\": \"W1TST\", \"version\": %d, %s}";
    send(
            json(
                put(group("")),
                information.formatted(
                    "Manager", 2 * round, "\"groupType\": {\"id\": \"%s\"}".formatted(type))),
            userLogin)
        .andExpect(status().isOk());
    send(json(
            put("/api/v1/admin/groups/" + groupId + "/names"),
            information.formatted(
                "Admin", 2 * round + 1, "\"groupTypeId\": \"%s\"".formatted(type))))
        .andExpect(status().isOk());
    send(
            json(
                put(group("/frequencies/" + frequency)),
                "{\"bandId\": \"%s\", \"frequency\": \"%d\", \"version\": %d}"
                    .formatted(band, round + 2, round)),
            userLogin)
        .andExpect(status().isOk());
    UUID template = savedId("SELECT id FROM net_template");
    send(
            json(
                    put(group("/net-templates/" + template)),
                    netTemplate("Round " + round, netType, band))
                .param("version", String.valueOf(round)),
            userLogin)
        .andExpect(status().isOk());
  }

  private UUID savedId(String sql) {
    return jdbcTemplate.queryForObject(sql, UUID.class);
  }

  /** The IDs of the type, the Net Type and the first Bands. */
  private List<String> usedEntries() {
    return jdbcTemplate.queryForList(
        """
        SELECT group_type_id::text FROM ncm_group
        UNION ALL SELECT net_type_id::text FROM net_template
        UNION ALL SELECT band_id::text FROM group_frequency WHERE position = 0
        """,
        String.class);
  }

  /** With one frequency on the first Band. */
  private ResultActions addNetTemplate(UUID netType, UUID... bands) throws Exception {
    return send(json(post(group("/net-templates")), netTemplate("A", netType, bands)), userLogin);
  }

  private static String netTemplate(String name, UUID netType, UUID... bands) {
    List<String> chosen = Stream.of(bands).map("{\"id\": \"%s\"}"::formatted).toList();
    return """
    {"name": "%s", "defaultNetName": "A", "netType": {"id": "%s"}, "bands": [%s],
     "frequencies": [{"band": %s, "frequency": "1"}]}
    """
        .formatted(name, netType, String.join(", ", chosen), chosen.getFirst());
  }

  private UUID idOf(String kind, String name) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM " + kind + " WHERE name = ? AND is_default AND NOT is_deleted",
        UUID.class,
        name);
  }

  private String group(String rest) {
    return "/api/v1/groups/" + groupId + rest;
  }

  private static MockHttpServletRequestBuilder list(String kind) {
    return get(ENTRIES).param("kind", kind);
  }

  private ResultActions add(String kind, String name) throws Exception {
    return send(json(post(ENTRIES), nameOf(name)).param("kind", kind));
  }

  private ResultActions rename(String kind, UUID id, long version, String name) throws Exception {
    return send(
        json(put(ENTRIES + "/" + id), nameOf(name))
            .param("kind", kind)
            .param("version", String.valueOf(version)));
  }

  private ResultActions remove(String kind, UUID id, long version) throws Exception {
    return send(
        delete(ENTRIES + "/" + id).param("kind", kind).param("version", String.valueOf(version)));
  }

  private static String nameOf(String name) {
    return "{\"name\": \"%s\"}".formatted(name);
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

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
