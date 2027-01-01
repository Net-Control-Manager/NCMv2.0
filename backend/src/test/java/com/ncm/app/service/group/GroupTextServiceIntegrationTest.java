package com.ncm.app.service.group;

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
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** A manager changes the Preambles and the Closings of a Group (spec A3.5 AC2, AC4, AC6). */
@ParameterizedClass
@CsvSource({"Preamble, preambles, group_preamble", "Closing, closings, group_closing"})
class GroupTextServiceIntegrationTest extends IntegrationTest {

  @Parameter(0)
  private String label;

  @Parameter(1)
  private String path;

  @Parameter(2)
  private String table;

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;
  @Autowired private TestGroups testGroups;
  @Autowired private TestUsers testUsers;
  @Autowired private TestAdmins testAdmins;
  @Autowired private TestLogin testLogin;
  @Autowired private TestAdminActions testAdminActions;
  @Autowired private WaitingRequests waitingRequests;
  @Autowired private JdbcTemplate jdbcTemplate;
  private AccountName manager;
  private Cookie login;
  private UUID groupId;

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
  void AC2_aTextIsSavedListedByNameAndChanged() throws Exception {
    create(login, " Weekly ", "<p>Hello</p>")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("Weekly"))
        .andExpect(jsonPath("$.text").value("<p>Hello</p>"))
        .andExpect(jsonPath("$.dateAdded").isNotEmpty())
        .andExpect(jsonPath("$.version").value(0));
    create(login, "emergency", "<p>Quiet</p>")
        .andExpect(header().string("Location", endsWith(path + "/" + idOf("emergency"))));
    UUID id = idOf("Weekly");

    change(login, id, 0, "Daily", "<p>Good <strong>morning</strong></p>")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));

    list()
        .andExpect(jsonPath("$[*].name", contains("Daily", "emergency")))
        .andExpect(jsonPath("$[0].id").value(id.toString()))
        .andExpect(jsonPath("$[0].text").value("<p>Good <strong>morning</strong></p>"))
        .andExpect(jsonPath("$[0].version").value(1));
    assertThat(
            jdbcTemplate.queryForList("SELECT DISTINCT added_by_user_id FROM " + table, UUID.class))
        .containsExactly(manager.id());
  }

  @Test
  void AC2_aDeletedTextStaysInTheDatabaseOnly() throws Exception {
    UUID id = add("Weekly", "<p>Hello</p>");

    remove(login, id, 0).andExpect(status().isNoContent());

    list().andExpect(jsonPath("$", hasSize(0)));
    remove(login, id, 1)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("This " + label + " doesn't exist any more."));
    change(login, id, 1, "Weekly", "<p>Hello</p>").andExpect(status().isNotFound());
    assertThat(storedText(id)).isEqualTo("<p>Hello</p>");
  }

  @Test
  void AC4_onlyTheAllowedFormattingIsStored() throws Exception {
    String hostile =
        "<h3 onclick=alert(1)>Hi</h3><script>alert(1)</script><p style=\"color:red\">a<img src=x"
            + " onerror=alert(1)><a href=\"javascript:alert(1)\">b</a>\u0000&#1;</p>";
    UUID id = add("Weekly", hostile);
    assertThat(storedText(id)).isEqualTo("<h3>Hi</h3><p>ab</p>");

    change(login, id, 0, "Weekly", "<ul><li>" + hostile)
        .andExpect(jsonPath("$.text").value("<ul><li><h3>Hi</h3><p>ab</p></li></ul>"));
    assertThat(storedText(id)).isEqualTo("<ul><li><h3>Hi</h3><p>ab</p></li></ul>");
  }

  /** Each "&" takes five characters when it is stored. */
  @Test
  void AC4_atMost20000CharactersAreStoredWithTheirFormatting() throws Exception {
    String most = "<p>" + "x".repeat(20_000 - 7) + "</p>";
    UUID id = add("Weekly", most);
    assertThat(storedText(id)).isEqualTo(most);

    create(login, "New", most + "x")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("text"));
    change(login, id, 0, "Weekly", most + "x").andExpect(status().isBadRequest());
    create(login, "New", "&".repeat(4_001))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TEXT_TOO_LONG"))
        .andExpect(
            jsonPath("$.detail")
                .value("The text can have at most 20,000 characters, with its formatting."));
    create(login, "Signs", "&".repeat(4_000)).andExpect(status().isCreated());
    change(login, id, 0, "Weekly", "&".repeat(4_001)).andExpect(status().isUnprocessableContent());
  }

  @Test
  void AC4_aTextWithNothingToReadIsRefused() throws Exception {
    UUID id = add("Weekly", "<p>Hello</p>");

    for (String empty : List.of("", "<p></p>", "<script>alert(1)</script>", "<p>&nbsp;</p>")) {
      create(login, "New", empty)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("TEXT_EMPTY"));
      change(login, id, 0, "Weekly", empty).andExpect(status().isUnprocessableContent());
    }
    assertThat(storedText(id)).isEqualTo("<p>Hello</p>");
  }

  @Test
  void AC4_aTextThatCannotBeReadIsRefusedAndNotStored() throws Exception {
    UUID id = add("Weekly", "<p>Hello</p>");

    for (String broken : List.of("<template><svg>".repeat(50), "<ul><h3><p><u><br>".repeat(48))) {
      create(login, "New", broken)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("TEXT_NOT_READABLE"));
      change(login, id, 0, "Weekly", broken).andExpect(status().isUnprocessableContent());
    }
    list().andExpect(jsonPath("$", hasSize(1)));
    assertThat(storedText(id)).isEqualTo("<p>Hello</p>");
  }

  @Test
  void AC2_aWrongNameOrAMissingValueIsRefused() throws Exception {
    UUID id = add("Weekly", "<p>Hello</p>");

    create(login, " ", "<p>Hello</p>").andExpect(status().isBadRequest());
    create(login, "x".repeat(101), "<p>Hello</p>").andExpect(status().isBadRequest());
    create(login, "New", null).andExpect(status().isBadRequest());
    send(put(address("/" + id)), login, "New", "<p>Hello</p>").andExpect(status().isBadRequest());
    send(delete(address("/" + id)), login).andExpect(status().isBadRequest());
  }

  @Test
  void AC6_aGroupHasAtMost25AlsoWithTwoAddedAtOnce() throws Exception {
    jdbcTemplate.update(
        """
        INSERT INTO %s (id, group_id, name, text, added_by_user_id, date_added, is_deleted)
        SELECT gen_random_uuid(), ?, 'many', '', ?, now(), number > 24
        FROM generate_series(1, 30) AS number
        """
            .formatted(table),
        groupId,
        manager.id());

    assertThat(
            waitingRequests.sendAtOnce(
                () -> create(login, "a", "a"), () -> create(login, "b", "b")))
        .containsExactlyInAnyOrder(201, 422);
    create(login, "c", "c")
        .andExpect(jsonPath("$.code").value("TOO_MANY_TEXTS"))
        .andExpect(jsonPath("$.detail").value("A Group can have at most 25 " + label + "s."));
  }

  @Test
  void AC6_anOlderVersionIsNeitherChangedNorDeleted() throws Exception {
    UUID id = add("Weekly", "first");
    change(login, id, 0, "Weekly", "second").andExpect(status().isOk());

    change(login, id, 0, "Weekly", "third")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));
    remove(login, id, 0).andExpect(status().isConflict());

    list().andExpect(jsonPath("$[0].text").value("second"));
  }

  @Test
  void AC6_ofTwoChangesAtOnceOneIsRefused() throws Exception {
    UUID id = add("Weekly", "first");

    assertThat(
            waitingRequests.sendAtOnce(
                () -> change(login, id, 0, "a", "a"), () -> change(login, id, 0, "b", "b")))
        .containsExactlyInAnyOrder(200, 409);
    assertThat(
            waitingRequests.sendAtOnce(
                () -> change(login, id, 1, "c", "c"), () -> remove(login, id, 1)))
        .isIn(List.of(200, 409), List.of(404, 204));
  }

  /** The User manages both Groups, so only the address is wrong. */
  @Test
  void AC6_aTextOfAnotherGroupOrOfTheOtherKindIsNotFound() throws Exception {
    UUID id = add("Weekly", "first");
    UUID first = groupId;
    groupId = testGroups.add("Other Club");
    testGroups.addManager(groupId, manager);

    list().andExpect(jsonPath("$", hasSize(0)));
    change(login, id, 0, "late", "late").andExpect(status().isNotFound());
    remove(login, id, 0).andExpect(status().isNotFound());

    groupId = first;
    String right = path;
    path = right.equals("closings") ? "preambles" : "closings";
    list().andExpect(jsonPath("$", hasSize(0)));
    change(login, id, 0, "late", "late").andExpect(status().isNotFound());
    remove(login, id, 0).andExpect(status().isNotFound());

    path = right;
    list().andExpect(jsonPath("$[0].version").value(0));
  }

  @Test
  void A27_AC12_whatAnAdminDoesAsTheUserIsRecorded() throws Exception {
    AccountName admin = testAdmins.add(newAddress(), "password-for-tests");
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    create(cookie, "Weekly", "secret words").andExpect(status().isCreated());
    UUID id = idOf("Weekly");
    change(cookie, id, 0, "changed", "secret words").andExpect(status().isOk());
    remove(cookie, id, 1).andExpect(status().isNoContent());

    assertThat(testAdminActions.on(manager.id()))
        .hasSize(3)
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsExactly(
            label + " created: " + id, label + " changed: " + id, label + " deleted: " + id);
  }

  private UUID add(String name, String text) throws Exception {
    create(login, name, text).andExpect(status().isCreated());
    return idOf(name);
  }

  private ResultActions list() throws Exception {
    return send(get(address("")), login).andExpect(status().isOk());
  }

  private ResultActions create(Cookie cookie, String name, String text) throws Exception {
    return send(post(address("")), cookie, name, text);
  }

  private ResultActions change(Cookie cookie, UUID id, long version, String name, String text)
      throws Exception {
    return send(
        put(address("/" + id)).param("version", String.valueOf(version)), cookie, name, text);
  }

  private ResultActions remove(Cookie cookie, UUID id, long version) throws Exception {
    return send(delete(address("/" + id)).param("version", String.valueOf(version)), cookie);
  }

  private ResultActions send(
      MockHttpServletRequestBuilder request, Cookie cookie, String name, String text)
      throws Exception {
    return send(
        request.contentType(MediaType.APPLICATION_JSON).content(content(name, text)), cookie);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie)
      throws Exception {
    return mockMvc.perform(request.cookie(cookie).with(csrfToken()));
  }

  private String content(String name, String text) {
    return jsonMapper.createObjectNode().put("name", name).put("text", text).toString();
  }

  private String address(String rest) {
    return "/api/v1/groups/" + groupId + "/" + path + rest;
  }

  private UUID idOf(String name) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM " + table + " WHERE name = ?", UUID.class, name);
  }

  private String storedText(UUID id) {
    return jdbcTemplate.queryForObject(
        "SELECT text FROM " + table + " WHERE id = ?", String.class, id);
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
