package com.ncm.app.controller;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.ncm.IntegrationTest;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Spec A3.3 AC8, for every endpoint of a Group, also a new one: it finds them itself. A new one
 * with a request body needs a right one here.
 */
class GroupEndpointAccessIntegrationTest extends IntegrationTest {

  private static final String GROUP_PATH = "/api/v1/groups/{groupId}";
  private static final String ID = "00000000-0000-0000-0000-000000000000";

  private static final String TEXT = "{\"name\": \"Welcome\", \"text\": \"<p>Hello</p>\"}";
  private static final String ROLL_CALL = "{\"name\": \"A\", \"callsigns\": []}";
  private static final String NET_TEMPLATE =
      "{\"name\": \"A\", \"defaultNetName\": \"A\", \"netType\": {\"name\": \"Weekly\"},"
          + " \"bands\": [], \"frequencies\": []}";

  private static final Map<String, String> JSON_BODIES =
      Map.ofEntries(
          Map.entry(
              "PUT " + GROUP_PATH,
              "{\"name\": \"A\", \"groupType\": {\"name\": \"Club\"},"
                  + " \"callsign\": \"W1TST\", \"version\": 0}"),
          Map.entry("POST " + GROUP_PATH + "/manager-invitations", "{\"callsign\": \"W1TST\"}"),
          Map.entry(
              "POST " + GROUP_PATH + "/frequencies",
              "{\"bandId\": \"%s\", \"frequency\": \"146.520\"}".formatted(ID)),
          Map.entry(
              "PUT " + GROUP_PATH + "/frequencies/{frequencyId}",
              "{\"bandId\": \"%s\", \"frequency\": \"146.520\", \"version\": 0}".formatted(ID)),
          Map.entry("PUT " + GROUP_PATH + "/frequencies/order", "{\"frequencies\": []}"),
          Map.entry("POST " + GROUP_PATH + "/roll-calls", ROLL_CALL),
          Map.entry("PUT " + GROUP_PATH + "/roll-calls/{rollCallId}", ROLL_CALL),
          Map.entry("POST " + GROUP_PATH + "/net-templates", NET_TEMPLATE),
          Map.entry("PUT " + GROUP_PATH + "/net-templates/{netTemplateId}", NET_TEMPLATE),
          Map.entry("POST " + GROUP_PATH + "/preambles", TEXT),
          Map.entry("PUT " + GROUP_PATH + "/preambles/{textId}", TEXT),
          Map.entry("POST " + GROUP_PATH + "/closings", TEXT),
          Map.entry("PUT " + GROUP_PATH + "/closings/{textId}", TEXT));

  private final MockMvc mockMvc;
  private final RequestMappingHandlerMapping requestMappingHandlerMapping;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  GroupEndpointAccessIntegrationTest(
      MockMvc mockMvc,
      RequestMappingHandlerMapping requestMappingHandlerMapping,
      TestGroups testGroups,
      TestUsers testUsers,
      TestLogin testLogin,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.requestMappingHandlerMapping = requestMappingHandlerMapping;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.jdbcTemplate = jdbcTemplate;
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  @Test
  void AC8_whoDoesNotManageTheGroupGetsTheSame404AtEveryEndpoint() throws Exception {
    AccountName former = addUser();
    AccountName stranger = addUser();
    UUID ofOthers = testGroups.add("Of others");
    testGroups.addManager(ofOthers, addUser());
    UUID deleted = testGroups.add("Deleted");
    testGroups.addManager(deleted, former);
    testGroups.markDeleted(deleted);

    assertThat(endpoints()).contains("GET " + GROUP_PATH).containsAll(JSON_BODIES.keySet());
    for (String endpoint : endpoints()) {
      String unknown = answer(endpoint, UUID.randomUUID(), stranger);
      assertThat(unknown).as(endpoint).contains("404", "This Group doesn't exist.");
      assertThat(answer(endpoint, ofOthers, stranger)).as(endpoint).isEqualTo(unknown);
      assertThat(answer(endpoint, deleted, former)).as(endpoint).isEqualTo(unknown);
    }
    assertThat(jdbcTemplate.queryForList("SELECT name FROM ncm_group ORDER BY name", String.class))
        .containsExactly("Deleted", "Of others");
  }

  /** Such as "PUT /api/v1/groups/{groupId}". */
  private List<String> endpoints() {
    return requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
        .flatMap(mapping ->
            mapping.getPatternValues().stream()
                .filter(path -> path.startsWith(GROUP_PATH))
                .flatMap(path ->
                    mapping.getMethodsCondition().getMethods().stream()
                        .map(method -> method + " " + path)))
        .sorted()
        .toList();
  }

  /** Status and body, without the address of the request, which is in every answer. */
  private String answer(String endpoint, UUID groupId, AccountName user) throws Exception {
    String[] parts = endpoint.split(" ");
    String path = parts[1].replace("{groupId}", groupId.toString()).replaceAll("\\{\\w+}", ID);
    Cookie login = testLogin.signIn(user);
    MockHttpServletResponse response =
        mockMvc
            .perform(
                request(HttpMethod.valueOf(parts[0]), path)
                    .cookie(login)
                    .param("version", endpoint.endsWith("/logo") ? ID : "0")
                    .contentType(
                        endpoint.endsWith("/logo")
                            ? MediaType.APPLICATION_OCTET_STREAM
                            : MediaType.APPLICATION_JSON)
                    .content(JSON_BODIES.getOrDefault(endpoint, "{}"))
                    .with(csrfToken()))
            .andReturn()
            .getResponse();
    return response.getStatus() + response.getContentAsString().replace(path, "");
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }
}
