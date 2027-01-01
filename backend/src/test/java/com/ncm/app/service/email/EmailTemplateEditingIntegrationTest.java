package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.dto.email.UpdateEmailLayoutRequest;
import com.ncm.app.dto.email.UpdateEmailTemplateRequest;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** Editing templates in the admin portal (spec A2.7 AC25, AC26). Each test's changes are undone. */
@Transactional
class EmailTemplateEditingIntegrationTest extends IntegrationTest {

  private static final String TEMPLATES = "/api/v1/admin/email-templates/";
  private static final String LAYOUT = "/api/v1/admin/email-layout";
  private static final String RESET = "password-reset";

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  private Cookie cookie;

  @Autowired
  EmailTemplateEditingIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate,
      ObjectMapper objectMapper) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @BeforeEach
  void logIn() throws Exception {
    cookie = testLogin.signInWithCode(admin);
  }

  /** So the text that NCM comes with passes its own rules, and no template lacks a sample value. */
  @Test
  void AC25_everyTemplateAndTheLayoutCanBePreviewedAndSavedUnchanged() throws Exception {
    List<String> keys =
        jdbcTemplate.queryForList("SELECT template_key FROM email_template", String.class);
    assertThat(keys).hasSizeGreaterThanOrEqualTo(15);

    for (String key : keys) {
      UpdateEmailTemplateRequest unchanged = editOf(template(key));
      send(post(TEMPLATES + key + "/preview"), unchanged)
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.htmlBody").value(containsString("Net Control Manager")));
      send(put(TEMPLATES + key), unchanged).andExpect(status().isOk());
    }
    UpdateEmailLayoutRequest layout = layout();
    send(post(LAYOUT + "/preview"), layout)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.htmlBody").value(containsString("The content of the email")));
    send(put(LAYOUT), layout).andExpect(status().isOk());
  }

  @Test
  void AC25_thePreviewShowsTheDraftWithSampleValuesAndSavesNothing() throws Exception {
    EmailTemplateResponse before = template(RESET);

    send(
            post(TEMPLATES + RESET + "/preview"),
            new UpdateEmailTemplateRequest("My {{accountKind}}", "<b>{{link}}</b>", "{{link}}", 0))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subject").value("My User"))
        .andExpect(
            jsonPath("$.htmlBody").value(containsString("<b>https://ncm.example/sample-link</b>")));

    assertThat(template(RESET)).isEqualTo(before);
    assertThat(testAdminActions.on(RESET)).isEmpty();
  }

  @Test
  void AC25_theEditorNamesTheValuesOfTheTemplate() throws Exception {
    assertThat(template(RESET).placeholders())
        .containsExactlyInAnyOrder("{{accountKind}}", "{{link}}");
    assertThat(template("station-locations-missing").placeholders())
        .containsExactlyInAnyOrder(
            "{{count}}",
            "{{#stations}} {{callsign}} {{/stations}}",
            "{{#isShortened}} ... {{/isShortened}}");
  }

  @Test
  void AC25_templatesAreFoundByAnyPartOfTheirText() throws Exception {
    mockMvc
        .perform(
            post(TEMPLATES + "search")
                .cookie(cookie)
                .with(csrfToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"PASSWORD-RES\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].templateKey").value(RESET));
  }

  @Test
  void AC26_aSavedEditIsRecordedWithTheAdmin() throws Exception {
    EmailTemplateResponse before = template(RESET);

    send(
            put(TEMPLATES + RESET),
            new UpdateEmailTemplateRequest("New", "{{link}}", "{{link}}", before.version()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subjectTemplate").value("New"))
        .andExpect(jsonPath("$.version").value(before.version() + 1));
    send(put(LAYOUT), layout()).andExpect(status().isOk());

    assertThat(testAdminActions.on(RESET)).containsExactly(by(admin, "EMAIL_TEMPLATE_CHANGED"));
    // There is only one layout, and other tests change it too.
    assertThat(testAdminActions.on("layout"))
        .filteredOn(action -> action.endsWith(admin.id().toString()))
        .containsExactly(by(admin, "EMAIL_LAYOUT_CHANGED"));
  }

  @Test
  void AC26_aRefusedEditIsNotSavedAndSaysWhy() throws Exception {
    EmailTemplateResponse before = template(RESET);

    expectRefused("{{link}}{{lnk}}", "EMAIL_TEMPLATE_VALUE_MISSING", "\"lnk\"");
    expectRefused("{{link}}{{>name}}", "EMAIL_TEMPLATE_INVALID", "include another");
    expectRefused("{{link}}{{#link}}", "EMAIL_TEMPLATE_INVALID", "'link'");
    expectRefused("{{{link}}}", "EMAIL_TEMPLATE_INVALID", "two braces");
    expectRefused("No link", "EMAIL_TEMPLATE_VALUE_REQUIRED", "{{link}}");

    assertThat(template(RESET)).isEqualTo(before);
    assertThat(testAdminActions.on(RESET)).isEmpty();
  }

  @Test
  void AC26_aChangeThatSomeoneElseMadeFirstIsNotOverwritten() throws Exception {
    UpdateEmailTemplateRequest edit = editOf(template(RESET));
    UpdateEmailLayoutRequest layout = layout();
    send(put(TEMPLATES + RESET), edit).andExpect(status().isOk());
    send(put(LAYOUT), layout).andExpect(status().isOk());

    send(put(TEMPLATES + RESET), edit).andExpect(status().isConflict());
    send(put(LAYOUT), layout).andExpect(status().isConflict());
  }

  @Test
  void AC26_savingNeedsARecentCodeAndEverythingNeedsAnAdmin() throws Exception {
    UpdateEmailTemplateRequest edit = editOf(template(RESET));
    UpdateEmailLayoutRequest layout = layout();

    cookie = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));
    send(put(TEMPLATES + RESET), edit).andExpect(status().isForbidden());
    send(put(LAYOUT), layout).andExpect(status().isForbidden());
    send(post(TEMPLATES + RESET + "/preview"), edit).andExpect(status().isOk());

    cookie = testLogin.signInWithCode(new AccountName(AccountKind.USER, UUID.randomUUID()));
    send(post(TEMPLATES + RESET + "/preview"), edit).andExpect(status().isForbidden());
    send(post(LAYOUT + "/preview"), layout).andExpect(status().isForbidden());
    mockMvc.perform(get(TEMPLATES + RESET).cookie(cookie)).andExpect(status().isForbidden());
    mockMvc.perform(get(LAYOUT).cookie(cookie)).andExpect(status().isForbidden());
  }

  private void expectRefused(String html, String code, String reason) throws Exception {
    UpdateEmailTemplateRequest edit =
        new UpdateEmailTemplateRequest("Subject", html, "{{link}}", template(RESET).version());
    for (MockHttpServletRequestBuilder request :
        List.of(put(TEMPLATES + RESET), post(TEMPLATES + RESET + "/preview"))) {
      send(request, edit)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value(code))
          .andExpect(jsonPath("$.detail").value(containsString(reason)));
    }
  }

  private EmailTemplateResponse template(String key) throws Exception {
    return read(TEMPLATES + key, EmailTemplateResponse.class);
  }

  /** The layout as it is now, as an edit that changes nothing. */
  private UpdateEmailLayoutRequest layout() throws Exception {
    return read(LAYOUT, UpdateEmailLayoutRequest.class);
  }

  private <T> T read(String path, Class<T> type) throws Exception {
    String json =
        mockMvc
            .perform(get(path).cookie(cookie))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return objectMapper.readValue(json, type);
  }

  private static UpdateEmailTemplateRequest editOf(EmailTemplateResponse template) {
    return new UpdateEmailTemplateRequest(
        template.subjectTemplate(),
        template.htmlTemplate(),
        template.textTemplate(),
        template.version());
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
    return mockMvc.perform(
        request
            .cookie(cookie)
            .with(csrfToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(body)));
  }
}
