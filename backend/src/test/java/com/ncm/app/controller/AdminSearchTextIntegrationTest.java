package com.ncm.app.controller;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import jakarta.servlet.http.Cookie;
import java.lang.reflect.RecordComponent;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Every text that an Admin can search or filter by, also a new one: the test finds them itself. */
class AdminSearchTextIntegrationTest extends IntegrationTest {

  private final MockMvc mockMvc;
  private final RequestMappingHandlerMapping requestMappingHandlerMapping;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;

  @Autowired
  AdminSearchTextIntegrationTest(
      MockMvc mockMvc,
      RequestMappingHandlerMapping requestMappingHandlerMapping,
      TestAdmins testAdmins,
      TestLogin testLogin) {
    this.mockMvc = mockMvc;
    this.requestMappingHandlerMapping = requestMappingHandlerMapping;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
  }

  /**
   * The database refuses this character, which would be an error 500. Without it, the request is
   * right, or names a status that doesn't exist (422).
   */
  @Test
  void AC1_aCharacterThatTheDatabaseRefusesIsAFaultyRequestInEverySearch() throws Exception {
    Cookie admin =
        testLogin.signInWithCode(
            testAdmins.addWithCompletedSetup(
                UUID.randomUUID() + "@example.com", "password-for-tests"));
    Map<String, Class<?>> searches = searches();

    assertThat(searches)
        .containsKeys(
            "/api/v1/admin/groups/search",
            "/api/v1/admin/users/search",
            "/api/v1/admin/stations/search");
    for (var search : searches.entrySet()) {
      for (String field : textsOf(search.getValue())) {
        assertThat(statusOf(search.getKey(), field, "a", admin))
            .as("%s %s", search.getKey(), field)
            .isIn(200, 422);
        assertThat(statusOf(search.getKey(), field, "a\\u0000b", admin))
            .as("%s %s", search.getKey(), field)
            .isEqualTo(400);
      }
    }
  }

  /** The request of each search, by its path. */
  private Map<String, Class<?>> searches() {
    return requestMappingHandlerMapping.getHandlerMethods().entrySet().stream()
        .flatMap(mapping ->
            mapping.getKey().getPatternValues().stream()
                .filter(path -> path.startsWith("/api/v1/admin/") && path.endsWith("/search"))
                .map(path -> Map.entry(path, requestOf(mapping.getValue()))))
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  private static Class<?> requestOf(HandlerMethod search) {
    return Stream.of(search.getMethodParameters())
        .filter(parameter -> parameter.hasParameterAnnotation(RequestBody.class))
        .map(MethodParameter::getParameterType)
        .findFirst()
        .orElseThrow();
  }

  private static String[] textsOf(Class<?> request) {
    return Stream.of(request.getRecordComponents())
        .filter(component -> component.getType() == String.class)
        .map(RecordComponent::getName)
        .toArray(String[]::new);
  }

  /** The required text is always there, so only the field itself can be faulty. */
  private int statusOf(String path, String field, String value, Cookie admin) throws Exception {
    String required = field.equals("text") ? "" : "\"text\": \"\", ";
    return mockMvc
        .perform(
            post(path)
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{%s\"%s\": \"%s\"}".formatted(required, field, value))
                .with(csrfToken()))
        .andReturn()
        .getResponse()
        .getStatus();
  }
}
