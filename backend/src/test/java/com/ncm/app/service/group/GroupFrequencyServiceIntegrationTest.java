package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** A manager changes the frequencies of a Group one at a time (spec A3.3 AC3, AC6). */
class GroupFrequencyServiceIntegrationTest extends IntegrationTest {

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
  private UUID band;

  @Autowired
  GroupFrequencyServiceIntegrationTest(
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
    band = testGroups.defaultId("band", "2m");
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
    jdbcTemplate.update("DELETE FROM band WHERE NOT is_default");
  }

  @Test
  void AC3_aFrequencyIsAddedAtTheEnd() throws Exception {
    add("first");
    String json =
        add(login, band, " second ")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.bandName").value("2m"))
            .andExpect(jsonPath("$.frequency").value("second"))
            .andExpect(jsonPath("$.version").value(0))
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(frequencies()).containsExactly("first", "second");
    add(login, band, "third").andExpect(header().string("Location", startsWith(path(""))));
    assertThat(JsonPath.<String>read(json, "$.id")).isEqualTo(idOf("second").toString());
  }

  /** The list on the page and the answer must agree, or the next change would be refused. */
  @Test
  void AC3_aFrequencyIsChangedAndItsAnswerHasTheNewVersion() throws Exception {
    UUID id = add("first");
    UUID other = testGroups.defaultId("band", "40m");

    change(login, id, other, "7.200", 0)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.bandName").value("40m"))
        .andExpect(jsonPath("$.frequency").value("7.200"))
        .andExpect(jsonPath("$.version").value(1));

    mockMvc
        .perform(get("/api/v1/groups/" + groupId).cookie(login))
        .andExpect(jsonPath("$.frequencies[0].bandName").value("40m"))
        .andExpect(jsonPath("$.frequencies[0].frequency").value("7.200"))
        .andExpect(jsonPath("$.frequencies[0].version").value(1));
    change(login, id, other, "7.210", 1).andExpect(status().isOk());
  }

  @Test
  void AC3_aFrequencyIsRemovedAndTheNextOneStillGoesToTheEnd() throws Exception {
    add("first");
    UUID second = add("second");
    add("third");

    remove(login, second, 0).andExpect(status().isNoContent());
    add("fourth");

    assertThat(frequencies()).containsExactly("first", "third", "fourth");
  }

  @Test
  void AC3_frequenciesAreReordered() throws Exception {
    List<UUID> ids = List.of(add("first"), add("second"), add("third"));

    String json =
        reorder(login, order(seen(ids.get(2), 0), seen(ids.get(0), 0), seen(ids.get(1), 0)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(frequencies()).containsExactly("third", "first", "second");
    assertThat(JsonPath.<List<String>>read(json, "$[*].frequency"))
        .containsExactly("third", "first", "second");
    assertThat(JsonPath.<List<Integer>>read(json, "$[*].version")).containsExactly(1, 1, 1);
    change(login, ids.get(2), band, "changed", 1).andExpect(status().isOk());
  }

  @Test
  void AC6_anOrderThatDoesNotFitTheListIsRefused() throws Exception {
    UUID first = add("first");
    UUID second = add("second");
    UUID ofAnother = addToAnotherGroup();
    change(login, second, band, "second", 0).andExpect(status().isOk());
    change(login, second, band, "changed", 0).andExpect(status().isOk());

    for (String wrong :
        List.of(
            order(),
            order(seen(first, 0)),
            order(seen(second, 0), seen(first, 0)),
            order(seen(second, 1), seen(first, 0), seen(ofAnother, 0)),
            order(seen(ofAnother, 0), seen(first, 0)),
            order(seen(first, 0), seen(first, 0)))) {
      reorder(login, wrong)
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.code").value("CONFLICT"));
    }
    assertThat(frequencies()).containsExactly("first", "changed");
  }

  @Test
  void AC6_anOlderVersionIsNeitherChangedNorRemoved() throws Exception {
    UUID id = add("first");
    change(login, id, band, "changed", 0).andExpect(status().isOk());

    change(login, id, band, "late", 0).andExpect(status().isConflict());
    remove(login, id, 0).andExpect(status().isConflict());

    assertThat(frequencies()).containsExactly("changed");
  }

  @Test
  void AC6_ofTwoChangesAtOnceOneIsRefused() throws Exception {
    UUID first = add("first");
    UUID second = add("second");
    String swapped = order(seen(second, 0), seen(first, 0));

    assertThat(
            waitingRequests.sendAtOnce(
                () -> change(login, first, band, "a", 0), () -> change(login, first, band, "b", 0)))
        .containsExactlyInAnyOrder(200, 409);
    change(login, first, band, "first", 1).andExpect(status().isOk());

    String current = order(seen(second, 0), seen(first, 2));
    assertThat(
            waitingRequests.sendAtOnce(
                () -> reorder(login, current), () -> change(login, first, band, "c", 2)))
        .containsExactlyInAnyOrder(200, 409);
    reorder(login, swapped).andExpect(status().isConflict());
  }

  @Test
  void AC6_twoOrdersAtOnceDoNotOverwriteEachOther() throws Exception {
    UUID first = add("first");
    UUID second = add("second");
    UUID third = add("third");

    List<Integer> answers =
        waitingRequests.sendAtOnce(
            () -> reorder(login, order(seen(second, 0), seen(first, 0), seen(third, 0))),
            () -> reorder(login, order(seen(first, 0), seen(third, 0), seen(second, 0))));

    assertThat(answers).containsExactlyInAnyOrder(200, 409);
  }

  @Test
  void AC3_severalAddedAtOnceAllGetAPlaceOfTheirOwn() {
    List<Integer> answers =
        waitingRequests.sendAtOnce(
            () -> add(login, band, "a"), () -> add(login, band, "b"), () -> add(login, band, "c"));

    assertThat(answers).containsOnly(201);
    assertThat(frequencies()).containsExactlyInAnyOrder("a", "b", "c");
  }

  @Test
  void AC3_aGroupHasAtMostFiftyAlsoWithTwoAddedAtOnce() throws Exception {
    jdbcTemplate.update(
        """
        INSERT INTO group_frequency (id, group_id, band_id, frequency, position)
        SELECT gen_random_uuid(), ?, ?, 'many', number FROM generate_series(0, 48) AS number
        """,
        groupId,
        band);

    List<Integer> answers =
        waitingRequests.sendAtOnce(() -> add(login, band, "a"), () -> add(login, band, "b"));

    assertThat(answers).containsExactlyInAnyOrder(201, 422);
    add(login, band, "c")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TOO_MANY_FREQUENCIES"));
    assertThat(frequencies()).hasSize(50);
  }

  @Test
  void AC8_aFrequencyOfAnotherGroupIsNeitherChangedNorRemoved() throws Exception {
    UUID ofAnother = addToAnotherGroup();

    change(login, ofAnother, band, "late", 0).andExpect(status().isNotFound());
    remove(login, ofAnother, 0).andExpect(status().isNotFound());

    assertThat(jdbcTemplate.queryForList("SELECT frequency FROM group_frequency", String.class))
        .containsExactly("of another");
  }

  /** Custom Bands are private, except where a Group already uses them (A3.1 §5.5). */
  @Test
  void AC3_aBandOfAnotherManagerIsOnlyAllowedIfTheGroupUsesIt() throws Exception {
    AccountName other = addUser();
    UUID custom = addBand(other);
    jdbcTemplate.update(
        "INSERT INTO group_frequency (id, group_id, band_id, frequency, position)"
            + " VALUES (gen_random_uuid(), ?, ?, 'of another', 0)",
        testGroups.add("Other Club"),
        custom);
    UUID id = add("first");

    add(login, custom, "x")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));
    change(login, id, custom, "x", 0)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("BAND_UNKNOWN"));

    testGroups.addManager(groupId, other);
    add(testLogin.signIn(other), custom, "second").andExpect(status().isCreated());
    add(login, custom, "third")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.bandName").value("Custom"));
  }

  @Test
  void AC3_aBandThatWasDeletedStaysWhereItIsButCannotBeChosen() throws Exception {
    UUID custom = addBand(manager);
    add(login, custom, "first").andExpect(status().isCreated());
    UUID second = add("second");
    jdbcTemplate.update("UPDATE band SET is_deleted = true WHERE id = ?", custom);

    change(login, idOf("first"), custom, "changed", 0)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.bandName").value("Custom"));
    change(login, second, custom, "x", 0).andExpect(status().isUnprocessableContent());
    add(login, custom, "x").andExpect(status().isUnprocessableContent());
  }

  @Test
  void AC3_wrongValuesAreRefused() throws Exception {
    UUID id = add("first");

    add(login, band, " ")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("frequency"));
    change(login, id, band, "a\\u0000b", 0).andExpect(status().isBadRequest());
    reorder(login, "{\"frequencies\": [{\"id\": \"%s\"}]}".formatted(id))
        .andExpect(status().isBadRequest());
    send(delete(path("/" + id)), login).andExpect(status().isBadRequest());
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecorded() throws Exception {
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    add(cookie, band, "first").andExpect(status().isCreated());
    UUID id = idOf("first");
    change(cookie, id, band, "changed", 0).andExpect(status().isOk());
    reorder(cookie, order(seen(id, 1))).andExpect(status().isOk());
    remove(cookie, id, 1).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(manager.id()))
        .hasSize(4)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsOnly("Group's frequencies changed: " + groupId);
  }

  private UUID add(String frequency) throws Exception {
    add(login, band, frequency).andExpect(status().isCreated());
    return idOf(frequency);
  }

  private UUID addToAnotherGroup() throws Exception {
    AccountName other = addUser();
    UUID otherGroup = testGroups.add("Other Club");
    testGroups.addManager(otherGroup, other);
    send(
            post("/api/v1/groups/" + otherGroup + "/frequencies")
                .contentType(MediaType.APPLICATION_JSON)
                .content(content(band, "of another", 0)),
            testLogin.signIn(other))
        .andExpect(status().isCreated());
    return idOf("of another");
  }

  private UUID addBand(AccountName owner) {
    UUID id = UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO band (id, name, is_default, owner_id) VALUES (?, 'Custom', false, ?)",
        id,
        owner.id());
    return id;
  }

  private ResultActions add(Cookie cookie, UUID bandId, String frequency) throws Exception {
    return send(post(path("")), cookie, content(bandId, frequency, 0));
  }

  private ResultActions change(Cookie cookie, UUID id, UUID bandId, String frequency, long version)
      throws Exception {
    return send(put(path("/" + id)), cookie, content(bandId, frequency, version));
  }

  private ResultActions reorder(Cookie cookie, String json) throws Exception {
    return send(put(path("/order")), cookie, json);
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
    return "/api/v1/groups/" + groupId + "/frequencies" + rest;
  }

  private static String content(UUID bandId, String frequency, long version) {
    return "{\"bandId\": \"%s\", \"frequency\": \"%s\", \"version\": %d}"
        .formatted(bandId, frequency, version);
  }

  private static String order(String... seen) {
    return Stream.of(seen).collect(Collectors.joining(", ", "{\"frequencies\": [", "]}"));
  }

  private static String seen(UUID id, long version) {
    return "{\"id\": \"%s\", \"version\": %d}".formatted(id, version);
  }

  private UUID idOf(String frequency) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM group_frequency WHERE frequency = ?", UUID.class, frequency);
  }

  private List<String> frequencies() {
    return jdbcTemplate.queryForList(
        "SELECT frequency FROM group_frequency WHERE group_id = ? ORDER BY position",
        String.class,
        groupId);
  }

  private AccountName addUser() {
    return testUsers.add(newAddress(), "password-for-tests");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
