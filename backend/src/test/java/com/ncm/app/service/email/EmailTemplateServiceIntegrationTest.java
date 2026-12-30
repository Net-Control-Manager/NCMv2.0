package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailLayoutResponse;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.dto.email.EmailTemplateSearchRequest;
import com.ncm.app.dto.email.EmailTemplateSummaryResponse;
import com.ncm.app.dto.email.UpdateEmailLayoutRequest;
import com.ncm.app.dto.email.UpdateEmailTemplateRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;

class EmailTemplateServiceIntegrationTest extends IntegrationTest {

  private static final String GREETING = "test-greeting";
  private static final Map<String, String> VALUES =
      Map.of("callsign", "W1AW", "netName", "SKYWARN");

  private final EmailTemplateService service;
  private final TestLogin testLogin;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  EmailTemplateServiceIntegrationTest(
      EmailTemplateService service, TestLogin testLogin, JdbcTemplate jdbcTemplate) {
    this.service = service;
    this.testLogin = testLogin;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void AC9_rendersInsideTheSeededAccessibleLayout() {
    EmailBody email = service.renderTemplate(GREETING, VALUES).sentBody();

    assertThat(email.subject()).isEqualTo("Hello W1AW");
    assertThat(email.htmlBody())
        .startsWith("<!DOCTYPE html>")
        .contains("<html lang=\"en\"")
        .contains("role=\"presentation\"")
        .contains("max-width:600px")
        .contains("<title>Hello W1AW</title>")
        .contains("<p>Hello <strong>W1AW</strong>, welcome to SKYWARN.</p>");
    assertThat(email.textBody())
        .startsWith("Hello W1AW, welcome to SKYWARN.")
        .contains("Net Control Manager")
        .doesNotContain("<");
  }

  @Test
  void AC8_previewsAnUnsavedDraftWithSampleValues() throws Exception {
    UpdateEmailTemplateRequest draft =
        new UpdateEmailTemplateRequest(
            "Draft {{callsign}}", "<p>{{callsign}}</p>", "{{callsign}}", 0);

    EmailBody preview = asAdmin(() -> service.previewTemplateDraft(GREETING, draft));

    assertThat(preview.subject()).isEqualTo("Draft <N0CALL>");
    assertThat(preview.htmlBody()).contains("<p>&lt;N0CALL&gt;</p>");
  }

  @Test
  void AC8_savesAnEditAndBumpsTheVersion() throws Exception {
    String key = insertTemplate();
    EmailTemplateResponse before = template(key);

    EmailTemplateResponse after =
        asAdmin(() ->
            service.updateTemplate(
                key,
                new UpdateEmailTemplateRequest(
                    "New {{x}}", "<p>{{x}}</p>", "{{x}}", before.version())));

    assertThat(after.subjectTemplate()).isEqualTo("New {{x}}");
    assertThat(after.version()).isEqualTo(before.version() + 1);
    assertThat(after.updatedAt()).isAfterOrEqualTo(before.updatedAt());
  }

  @Test
  void AC8_refusesAnEditOfAnOutdatedVersion() throws Exception {
    String key = insertTemplate();
    long version = template(key).version();
    asAdmin(() ->
        service.updateTemplate(
            key, new UpdateEmailTemplateRequest("First", "<p>1</p>", "1", version)));

    assertThatThrownBy(() ->
            asAdmin(() ->
                service.updateTemplate(
                    key, new UpdateEmailTemplateRequest("Second", "<p>2</p>", "2", version))))
        .isInstanceOf(ConflictException.class);
    assertThat(template(key).subjectTemplate()).isEqualTo("First");
  }

  @Test
  void AC8_refusesAnEditThatDoesNotParse() throws Exception {
    String key = insertTemplate();
    long version = template(key).version();

    assertThatThrownBy(() ->
            asAdmin(() ->
                service.updateTemplate(
                    key, new UpdateEmailTemplateRequest("ok", "{{#open}}", "ok", version))))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EMAIL_TEMPLATE_INVALID");
  }

  @Test
  void AC8_editsTheLayoutWithOptimisticLocking() throws Exception {
    EmailLayoutResponse layout = layout();

    EmailLayoutResponse saved =
        asAdmin(() ->
            service.updateLayout(
                new UpdateEmailLayoutRequest(
                    layout.htmlLayout(), layout.textLayout(), layout.version())));

    assertThat(saved.version()).isEqualTo(layout.version() + 1);
    assertThatThrownBy(() ->
            asAdmin(() ->
                service.updateLayout(
                    new UpdateEmailLayoutRequest(
                        layout.htmlLayout(), layout.textLayout(), layout.version()))))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void AC9_refusesALayoutWithoutTheBody() throws Exception {
    EmailLayoutResponse layout = layout();

    expectLayoutRefused(
        "<html>{{subject}}</html>", layout.textLayout(), "EMAIL_LAYOUT_BODY_MISSING");
    expectLayoutRefused(layout.htmlLayout(), "-- NCM", "EMAIL_LAYOUT_BODY_MISSING");
  }

  @Test
  void AC9_refusesAnHtmlLayoutThatEscapesTheBody() throws Exception {
    expectLayoutRefused(
        "<html>{{body}}</html>", layout().textLayout(), "EMAIL_LAYOUT_BODY_MISSING");
  }

  @Test
  void AC9_refusesALayoutWithAnUnknownValue() throws Exception {
    expectLayoutRefused(
        "<html>{{sitename}}{{{body}}}</html>",
        layout().textLayout(),
        "EMAIL_TEMPLATE_VALUE_MISSING");
  }

  @Test
  void A27_AC2_listsTemplatesByKey() throws Exception {
    PageRequest firstPage = PageRequest.of(0, 100, Sort.by("templateKey"));

    assertThat(
            asAdmin(() -> service.searchTemplates(new EmailTemplateSearchRequest(""), firstPage)))
        .extracting(EmailTemplateSummaryResponse::templateKey)
        .contains(GREETING)
        .isSorted();
  }

  @Test
  void unknownTemplateIsNotFound() {
    assertThatThrownBy(() -> service.renderTemplate("no-such-template", VALUES))
        .isInstanceOf(NotFoundException.class);
  }

  private void expectLayoutRefused(String htmlLayout, String textLayout, String code)
      throws Exception {
    EmailLayoutResponse before = layout();

    assertThatThrownBy(() ->
            asAdmin(() ->
                service.updateLayout(
                    new UpdateEmailLayoutRequest(htmlLayout, textLayout, before.version()))))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo(code);
    assertThat(layout()).isEqualTo(before);
  }

  private EmailTemplateResponse template(String key) throws Exception {
    return asAdmin(() -> service.getTemplate(key));
  }

  private EmailLayoutResponse layout() throws Exception {
    return asAdmin(service::getLayout);
  }

  private <T> T asAdmin(Supplier<T> action) throws Exception {
    AtomicReference<T> result = new AtomicReference<>();
    testLogin.runWithCode(
        new AccountName(AccountKind.ADMIN, UUID.randomUUID()), () -> result.set(action.get()));
    return result.get();
  }

  private String insertTemplate() {
    String key = "test-" + UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO email_template (template_key, description, subject_template, html_template,"
            + " text_template, sample_values, required_values)"
            + " VALUES (?, 'test', 'Subject', '<p>Body</p>', 'Body', '{\"x\": \"sample\"}', '{}')",
        key);
    return key;
  }
}
