package com.ncm.app.service.net;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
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

/** A manager changes the Roll Calls of a Group (spec A3.4 AC7 to AC9). */
class RollCallServiceIntegrationTest extends IntegrationTest {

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
  RollCallServiceIntegrationTest(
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
  void AC7_aRollCallIsSavedInItsOrderAndInCapitals() throws Exception {
    String json =
        create(login, " Members ", "w1c", " W1a ", "Red-Cross-2")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Members"))
            .andExpect(jsonPath("$.callsigns", contains("W1C", "W1A", "RED-CROSS-2")))
            .andExpect(jsonPath("$.version").value(0))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String id = JsonPath.read(json, "$.id");

    create(login, "another").andExpect(header().string("Location", endsWith(idOf("another") + "")));
    list()
        .andExpect(jsonPath("$[*].name", contains("another", "Members")))
        .andExpect(jsonPath("$[1].id").value(id))
        .andExpect(jsonPath("$[1].callsigns", contains("W1C", "W1A", "RED-CROSS-2")));
  }

  /** The list and the answer must agree, or the next change would be refused. */
  @Test
  void AC7_nameOrderAndCallsignsAreChanged() throws Exception {
    UUID id = add("Members", "W1A", "W1B", "W1C");

    change(login, id, 0, "Members", "W1C", "W1A", "W1B")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.callsigns", contains("W1C", "W1A", "W1B")))
        .andExpect(jsonPath("$.version").value(1));
    change(login, id, 1, "Friends", "W1B", "W1D").andExpect(status().isOk());

    list()
        .andExpect(jsonPath("$[0].name").value("Friends"))
        .andExpect(jsonPath("$[0].callsigns", contains("W1B", "W1D")))
        .andExpect(jsonPath("$[0].version").value(2));
  }

  @Test
  void AC7_aCallsignTwiceIsRefusedAlsoInOtherLettersOrWithSpaces() throws Exception {
    UUID id = add("Members", "W1A");

    for (String again : List.of("W1A", "w1a", " W1A ")) {
      create(login, "New", "W1A", "W1B", again)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("CALLSIGN_TWICE"));
      change(login, id, 0, "Members", again, "W1A").andExpect(status().isUnprocessableContent());
    }
    list().andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].version").value(0));
  }

  @Test
  void AC7_atMost200CallsignsAreSaved() throws Exception {
    String[] most = IntStream.range(0, 200).mapToObj(n -> "W1T" + n).toArray(String[]::new);
    UUID id = add("Members", most);
    String[] tooMany = Stream.concat(Stream.of(most), Stream.of("W1A")).toArray(String[]::new);

    create(login, "New", tooMany)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("callsigns"));
    change(login, id, 0, "Members", tooMany).andExpect(status().isBadRequest());

    String[] reversed = List.of(most).reversed().toArray(String[]::new);
    change(login, id, 0, "Members", reversed)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.callsigns", contains(reversed)));
  }

  /** Otherwise one request could ask for an answer with hundreds of thousands of errors. */
  @Test
  void AC7_ofAMuchTooLongListOnlyTheStartIsChecked() throws Exception {
    String[] empty = Collections.nCopies(50_000, "").toArray(String[]::new);

    create(login, "New", empty)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors", hasSize(202)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "W1", "W1 AW", "W1AW/4", "---", "ABCDEFGHIJKLMNOPQRSTU", "W1\\u0000"})
  void AC7_aTextThatIsNoCallsignIsRefused(String wrong) throws Exception {
    create(login, "New", "W1A", wrong)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("callsigns[1]"));
  }

  @Test
  void AC7_aWrongNameOrAMissingValueIsRefused() throws Exception {
    UUID id = add("Members");

    create(login, " ").andExpect(status().isBadRequest());
    create(login, "x".repeat(101)).andExpect(status().isBadRequest());
    send(post(path("")), login, "{\"name\": \"New\"}").andExpect(status().isBadRequest());
    send(post(path("")), login, "{\"name\": \"New\", \"callsigns\": [null]}")
        .andExpect(status().isBadRequest());
    send(put(path("/" + id)), login, "{\"name\": \"New\", \"callsigns\": []}")
        .andExpect(status().isBadRequest());
    send(delete(path("/" + id)), login).andExpect(status().isBadRequest());
  }

  @Test
  void AC7_aGroupHasAtMost50RollCallsAlsoWithTwoAddedAtOnce() throws Exception {
    jdbcTemplate.update(
        """
        INSERT INTO roll_call (id, group_id, name, is_deleted)
        SELECT gen_random_uuid(), ?, 'many', number > 49 FROM generate_series(1, 60) AS number
        """,
        groupId);

    assertThat(waitingRequests.sendAtOnce(() -> create(login, "a"), () -> create(login, "b")))
        .containsExactlyInAnyOrder(201, 422);
    create(login, "c").andExpect(jsonPath("$.code").value("TOO_MANY_ROLL_CALLS"));
  }

  @Test
  void AC8_aDeletedRollCallStaysInTheDatabaseOnly() throws Exception {
    UUID id = add("Members", "W1A");

    remove(login, id, 0).andExpect(status().isNoContent());

    list().andExpect(jsonPath("$", hasSize(0)));
    remove(login, id, 1).andExpect(status().isNotFound());
    change(login, id, 1, "Members").andExpect(status().isNotFound());
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT callsign FROM roll_call_callsign WHERE roll_call_id = ?", String.class, id))
        .containsExactly("W1A");
  }

  @Test
  void AC8_netTemplatesThatUsedADeletedRollCallHaveNoneAndANewVersion() throws Exception {
    UUID id = add("Members");
    UUID other = add("Others");
    addTemplate("with", id);
    addTemplate("without", other);

    remove(login, id, 0).andExpect(status().isNoContent());

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT concat_ws(' ', name, roll_call_id, version) FROM net_template ORDER BY name",
                String.class))
        .containsExactly("with 1", "without " + other + " 0");
  }

  @Test
  void AC9_anOlderVersionIsNeitherChangedNorDeleted() throws Exception {
    UUID id = add("Members", "W1A");
    change(login, id, 0, "Members", "W1B").andExpect(status().isOk());

    change(login, id, 0, "Members", "W1C")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));
    remove(login, id, 0).andExpect(status().isConflict());

    list().andExpect(jsonPath("$[0].callsigns", contains("W1B")));
  }

  @Test
  void AC9_ofTwoChangesAtOnceOneIsRefused() throws Exception {
    UUID id = add("Members", "W1A");

    assertThat(
            waitingRequests.sendAtOnce(
                () -> change(login, id, 0, "a", "W1B"), () -> change(login, id, 0, "b", "W1C")))
        .containsExactlyInAnyOrder(200, 409);
    assertThat(
            waitingRequests.sendAtOnce(
                () -> change(login, id, 1, "c", "W1B"), () -> remove(login, id, 1)))
        .isIn(List.of(200, 409), List.of(404, 204));
  }

  /** The User manages both Groups, so only the address is wrong. */
  @Test
  void AC9_aRollCallOfAnotherGroupIsNotFound() throws Exception {
    UUID id = add("Members", "W1A");
    UUID first = groupId;
    groupId = testGroups.add("Other Club");
    testGroups.addManager(groupId, manager);

    list().andExpect(jsonPath("$", hasSize(0)));
    change(login, id, 0, "late")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("This Roll Call doesn't exist any more."));
    remove(login, id, 0).andExpect(status().isNotFound());

    groupId = first;
    list().andExpect(jsonPath("$[0].version").value(0));
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecorded() throws Exception {
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    create(cookie, "Members").andExpect(status().isCreated());
    UUID id = idOf("Members");
    change(cookie, id, 0, "changed").andExpect(status().isOk());
    remove(cookie, id, 1).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(manager.id()))
        .hasSize(3)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsExactly(
            "Roll Call created: " + id, "Roll Call changed: " + id, "Roll Call deleted: " + id);
  }

  private UUID add(String name, String... callsigns) throws Exception {
    create(login, name, callsigns).andExpect(status().isCreated());
    return idOf(name);
  }

  private void addTemplate(String name, UUID rollCallId) {
    jdbcTemplate.update(
        """
        INSERT INTO net_template (id, group_id, name, default_net_name, net_type_id, roll_call_id)
        VALUES (gen_random_uuid(), ?, ?, 'Net', ?, ?)
        """,
        groupId,
        name,
        testGroups.defaultId("net_type", "Weekly"),
        rollCallId);
  }

  private ResultActions list() throws Exception {
    return send(get(path("")), login).andExpect(status().isOk());
  }

  private ResultActions create(Cookie cookie, String name, String... callsigns) throws Exception {
    return send(post(path("")), cookie, content(name, callsigns));
  }

  private ResultActions change(
      Cookie cookie, UUID id, long version, String name, String... callsigns) throws Exception {
    return send(
        put(path("/" + id)).param("version", String.valueOf(version)),
        cookie,
        content(name, callsigns));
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
    return "/api/v1/groups/" + groupId + "/roll-calls" + rest;
  }

  private static String content(String name, String... callsigns) {
    String list =
        Stream.of(callsigns)
            .map(callsign -> "\"" + callsign + "\"")
            .collect(Collectors.joining(", ", "[", "]"));
    return "{\"name\": \"%s\", \"callsigns\": %s}".formatted(name, list);
  }

  private UUID idOf(String name) {
    return jdbcTemplate.queryForObject("SELECT id FROM roll_call WHERE name = ?", UUID.class, name);
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
