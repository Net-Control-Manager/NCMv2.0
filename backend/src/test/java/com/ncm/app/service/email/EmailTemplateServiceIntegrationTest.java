package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailLayoutResponse;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.dto.email.UpdateEmailLayoutRequest;
import com.ncm.app.dto.email.UpdateEmailTemplateRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class EmailTemplateServiceIntegrationTest extends IntegrationTest {

  private static final String GREETING = "test-greeting";
  private static final Map<String, String> VALUES =
      Map.of("callsign", "W1AW", "netName", "SKYWARN");

  private final EmailTemplateService service;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  EmailTemplateServiceIntegrationTest(EmailTemplateService service, JdbcTemplate jdbcTemplate) {
    this.service = service;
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
  void AC8_previewsAnUnsavedDraftWithSampleValues() {
    UpdateEmailTemplateRequest draft =
        new UpdateEmailTemplateRequest(
            "Draft {{callsign}}", "<p>{{callsign}}</p>", "{{callsign}}", 0);

    EmailBody preview = service.previewTemplateDraft(draft, Map.of("callsign", "<K5ABC>"));

    assertThat(preview.subject()).isEqualTo("Draft <K5ABC>");
    assertThat(preview.htmlBody()).contains("<p>&lt;K5ABC&gt;</p>");
  }

  @Test
  void AC8_savesAnEditAndBumpsTheVersion() {
    String key = insertTemplate();
    EmailTemplateResponse before = service.getTemplate(key);

    EmailTemplateResponse after =
        service.updateTemplate(
            key,
            new UpdateEmailTemplateRequest("New {{x}}", "<p>{{x}}</p>", "{{x}}", before.version()));

    assertThat(after.subjectTemplate()).isEqualTo("New {{x}}");
    assertThat(after.version()).isEqualTo(before.version() + 1);
    assertThat(after.updatedAt()).isAfterOrEqualTo(before.updatedAt());
  }

  @Test
  void AC8_refusesAnEditOfAnOutdatedVersion() {
    String key = insertTemplate();
    long version = service.getTemplate(key).version();
    service.updateTemplate(key, new UpdateEmailTemplateRequest("First", "<p>1</p>", "1", version));

    assertThatThrownBy(() ->
            service.updateTemplate(
                key, new UpdateEmailTemplateRequest("Second", "<p>2</p>", "2", version)))
        .isInstanceOf(ConflictException.class);
    assertThat(service.getTemplate(key).subjectTemplate()).isEqualTo("First");
  }

  @Test
  void AC8_refusesAnEditThatDoesNotParse() {
    String key = insertTemplate();
    long version = service.getTemplate(key).version();

    assertThatThrownBy(() ->
            service.updateTemplate(
                key, new UpdateEmailTemplateRequest("ok", "{{#open}}", "ok", version)))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EMAIL_TEMPLATE_INVALID");
  }

  @Test
  void AC8_editsTheLayoutWithOptimisticLocking() {
    EmailLayoutResponse layout = service.getLayout();

    EmailLayoutResponse saved =
        service.updateLayout(
            new UpdateEmailLayoutRequest(
                layout.htmlLayout(), layout.textLayout(), layout.version()));

    assertThat(saved.version()).isEqualTo(layout.version() + 1);
    assertThatThrownBy(() ->
            service.updateLayout(
                new UpdateEmailLayoutRequest(
                    layout.htmlLayout(), layout.textLayout(), layout.version())))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void AC9_refusesALayoutWithoutTheBody() {
    EmailLayoutResponse layout = service.getLayout();

    expectLayoutRefused(
        "<html>{{subject}}</html>", layout.textLayout(), "EMAIL_LAYOUT_BODY_MISSING");
    expectLayoutRefused(layout.htmlLayout(), "-- NCM", "EMAIL_LAYOUT_BODY_MISSING");
  }

  @Test
  void AC9_refusesAnHtmlLayoutThatEscapesTheBody() {
    expectLayoutRefused(
        "<html>{{body}}</html>", service.getLayout().textLayout(), "EMAIL_LAYOUT_BODY_MISSING");
  }

  @Test
  void AC9_refusesALayoutWithAnUnknownValue() {
    expectLayoutRefused(
        "<html>{{sitename}}{{{body}}}</html>",
        service.getLayout().textLayout(),
        "EMAIL_TEMPLATE_VALUE_MISSING");
  }

  @Test
  void listsTemplatesByKey() {
    assertThat(service.listTemplates())
        .extracting(EmailTemplateResponse::templateKey)
        .contains(GREETING)
        .isSorted();
  }

  @Test
  void unknownTemplateIsNotFound() {
    assertThatThrownBy(() -> service.renderTemplate("no-such-template", VALUES))
        .isInstanceOf(NotFoundException.class);
  }

  private void expectLayoutRefused(String htmlLayout, String textLayout, String code) {
    EmailLayoutResponse before = service.getLayout();

    assertThatThrownBy(() ->
            service.updateLayout(
                new UpdateEmailLayoutRequest(htmlLayout, textLayout, before.version())))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo(code);
    assertThat(service.getLayout()).isEqualTo(before);
  }

  private String insertTemplate() {
    String key = "test-" + UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO email_template (template_key, description, subject_template, html_template,"
            + " text_template) VALUES (?, 'test', 'Subject', '<p>Body</p>', 'Body')",
        key);
    return key;
  }
}
