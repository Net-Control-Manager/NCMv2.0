package com.ncm.app.controller;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Who reaches the Admins' endpoints about Groups and the default entries (spec A3.7 AC3, AC6), also
 * new ones: it finds them itself. A new one with a request body needs a right one here.
 */
class AdminGroupEndpointAccessIntegrationTest extends IntegrationTest {

  private static final String GROUPS = "/api/v1/admin/groups";
  private static final String GROUP = GROUPS + "/{groupId}";
  private static final String ID = "00000000-0000-0000-0000-000000000000";
  private static final String DEFAULT_ENTRIES = "/api/v1/admin/default-entries";
  private static final String SEARCH = "POST " + GROUPS + "/search";

  private static final Map<String, String> JSON_BODIES =
      Map.ofEntries(
          Map.entry(SEARCH, "{\"text\": \"\"}"),
          Map.entry(
              "PUT " + GROUP + "/names",
              "{\"name\": \"A\", \"groupTypeId\": \"%s\", \"callsign\": \"W1TST\", \"version\": 0}"
                  .formatted(ID)),
          Map.entry("POST " + GROUP + "/manager-invitations", "{\"email\": \"a@example.com\"}"),
          Map.entry(
              "POST " + GROUP + "/frequencies",
              "{\"bandId\": \"%s\", \"frequency\": \"146.520\"}".formatted(ID)),
          Map.entry(
              "PUT " + GROUP + "/frequencies/{frequencyId}",
              "{\"bandId\": \"%s\", \"frequency\": \"146.520\", \"version\": 0}".formatted(ID)),
          Map.entry("PUT " + GROUP + "/frequencies/order", "{\"frequencies\": []}"),
          Map.entry("POST " + DEFAULT_ENTRIES, "{\"name\": \"2m\"}"),
          Map.entry("PUT " + DEFAULT_ENTRIES + "/{entryId}", "{\"name\": \"2m\"}"));

  private final MockMvc mockMvc;
  private final RequestMappingHandlerMapping requestMappingHandlerMapping;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private UUID groupId;
  private AccountName manager;

  @Autowired
  AdminGroupEndpointAccessIntegrationTest(
      MockMvc mockMvc,
      RequestMappingHandlerMapping requestMappingHandlerMapping,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin) {
    this.mockMvc = mockMvc;
    this.requestMappingHandlerMapping = requestMappingHandlerMapping;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testStations = testStations;
    this.testLogin = testLogin;
  }

  @BeforeEach
  void addGroup() {
    groupId = testGroups.add("Test Club");
    manager = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
    testGroups.addManager(groupId, manager);
  }

  @AfterEach
  void deleteEverything() {
    testGroups.deleteAll();
    testStations.deleteAll();
  }

  @Test
  void AC6_nobodyButAnAdminReachesAnyOfThem() throws Exception {
    Cookie callsignOnly = testStations.signIn("W1ABC");
    Cookie asManager = testLogin.signIn(manager);
    Cookie adminWithoutCode = testLogin.signIn(addAdmin());

    assertThat(endpoints()).contains("GET " + GROUP).containsAll(JSON_BODIES.keySet());
    for (String endpoint : endpoints()) {
      assertThat(statusOf(endpoint)).as(endpoint).isEqualTo(401);
      assertThat(statusOf(endpoint, callsignOnly)).as(endpoint).isEqualTo(401);
      assertThat(statusOf(endpoint, asManager)).as(endpoint).isEqualTo(403);
      assertThat(statusOf(endpoint, adminWithoutCode)).as(endpoint).isIn(401, 403);
    }
  }

  @Test
  void AC6_everyChangeNeedsARecentCode() throws Exception {
    Cookie withOldCode = testLogin.signInWithOldCode(addAdmin(), Duration.ofMinutes(11));

    for (String endpoint : endpoints()) {
      String answer = answerTo(endpoint, withOldCode).getContentAsString();
      if (endpoint.startsWith("GET ") || endpoint.equals(SEARCH)) {
        assertThat(answer).as(endpoint).doesNotContain("RECENT_CODE_REQUIRED");
      } else {
        assertThat(answer).as(endpoint).contains("RECENT_CODE_REQUIRED");
      }
    }
  }

  /** Website, description, logo, texts, Net Templates, Roll Calls, and deleting the Group. */
  @Test
  void AC3_whatAnAdminMustNotChangeHasNoEndpoint() {
    assertThat(
            endpoints().stream()
                .filter(endpoint -> endpoint.contains(GROUPS) && !endpoint.startsWith("GET ")))
        .containsExactlyInAnyOrder(
            SEARCH,
            "PUT " + GROUP + "/names",
            "POST " + GROUP + "/restore",
            "POST " + GROUP + "/frequencies",
            "PUT " + GROUP + "/frequencies/order",
            "PUT " + GROUP + "/frequencies/{frequencyId}",
            "DELETE " + GROUP + "/frequencies/{frequencyId}",
            "POST " + GROUP + "/manager-invitations",
            "DELETE " + GROUP + "/manager-invitations/{invitationId}",
            "DELETE " + GROUP + "/managers/{managerId}");
  }

  @Test
  void AC1_aGroupThatDoesNotExistIsNotFound() throws Exception {
    Cookie admin = testLogin.signInWithCode(addAdmin());
    groupId = UUID.randomUUID();

    for (String endpoint : endpoints()) {
      if (endpoint.contains("{groupId}")) {
        assertThat(statusOf(endpoint, admin)).as(endpoint).isEqualTo(404);
      }
    }
  }

  private AccountName addAdmin() {
    return testAdmins.addWithCompletedSetup(
        UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  /** Such as "GET /api/v1/admin/groups/{groupId}". */
  private List<String> endpoints() {
    return requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
        .flatMap(mapping ->
            mapping.getPatternValues().stream()
                .filter(path -> path.startsWith(GROUPS) || path.startsWith(DEFAULT_ENTRIES))
                .flatMap(path ->
                    mapping.getMethodsCondition().getMethods().stream()
                        .map(method -> method + " " + path)))
        .sorted()
        .toList();
  }

  private int statusOf(String endpoint, Cookie... login) throws Exception {
    return answerTo(endpoint, login).getStatus();
  }

  private MockHttpServletResponse answerTo(String endpoint, Cookie... login) throws Exception {
    String[] parts = endpoint.split(" ");
    String path = parts[1].replace("{groupId}", groupId.toString()).replaceAll("\\{\\w+}", ID);
    var request =
        request(HttpMethod.valueOf(parts[0]), path)
            .param("version", "0")
            .param("kind", "BAND")
            .contentType(MediaType.APPLICATION_JSON)
            .content(JSON_BODIES.getOrDefault(endpoint, "{}"))
            .with(csrfToken());
    return mockMvc
        .perform(login.length == 0 ? request : request.cookie(login))
        .andReturn()
        .getResponse();
  }
}
