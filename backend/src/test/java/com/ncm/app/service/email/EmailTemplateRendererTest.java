package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.email.EmailTemplateRenderer.LayoutText;
import com.ncm.app.service.email.EmailTemplateRenderer.TemplateText;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EmailTemplateRendererTest {

  private static final LayoutText LAYOUT =
      new LayoutText("<html><title>{{subject}}</title>{{{body}}}</html>", "{{{body}}}\n-- NCM");
  private static final TemplateText GREETING =
      new TemplateText("Hello {{callsign}}", "<p>Hello {{callsign}}</p>", "Hello {{callsign}}");

  private final EmailTemplateRenderer renderer = new EmailTemplateRenderer();

  @Test
  void AC8_escapesValuesInHtmlButNotInText() {
    EmailBody email = renderer.render(GREETING, LAYOUT, Map.of("callsign", "<b>&</b>"));

    assertThat(email.htmlBody()).contains("<p>Hello &lt;b&gt;&amp;&lt;/b&gt;</p>");
    assertThat(email.textBody()).startsWith("Hello <b>&</b>");
    assertThat(email.subject()).isEqualTo("Hello <b>&</b>");
  }

  @Test
  void AC8_escapesTheSubjectInsideTheHtmlLayout() {
    EmailBody email = renderer.render(GREETING, LAYOUT, Map.of("callsign", "<script>"));

    assertThat(email.htmlBody()).contains("<title>Hello &lt;script&gt;</title>");
  }

  @Test
  void AC8_valuesAreReadAsMapKeysOnlyNeverThroughMethods() {
    TemplateText probing = new TemplateText("s", "{{callsign.class.name}}", "t");

    assertThatThrownBy(() -> renderer.render(probing, LAYOUT, Map.of("callsign", "W1AW")))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EMAIL_TEMPLATE_VALUE_MISSING");
  }

  @Test
  void AC8_nestedMapsAndListsWork() {
    TemplateText list =
        new TemplateText("s", "{{#stations}}<li>{{callsign}}</li>{{/stations}}", "t");

    EmailBody email =
        renderer.render(list, LAYOUT, Map.of("stations", List.of(Map.of("callsign", "W1AW"))));

    assertThat(email.htmlBody()).contains("<li>W1AW</li>");
  }

  @Test
  void AC18_secretsAreFilledInForSendingAndHiddenForTheLogAtAnyDepth() {
    TemplateText template =
        new TemplateText(
            "Code {{code}}",
            "<a href=\"{{link}}\">{{callsign}}</a>",
            "{{#codes}}{{code}} {{/codes}}");
    Map<String, ?> values =
        Map.of(
            "callsign",
            "W1AW",
            "code",
            new SecretValue("123456"),
            "link",
            new SecretValue("https://ncm.test/reset?a=1&t=abc"),
            "codes",
            List.of(Map.of("code", new SecretValue("654321"))));

    EmailBody sent = renderer.render(template, LAYOUT, values);
    EmailBody logged = renderer.renderForLog(template, LAYOUT, values);

    assertThat(sent.subject()).isEqualTo("Code 123456");
    assertThat(sent.htmlBody())
        .contains("Code 123456")
        .contains("href=\"https://ncm.test/reset?a&#x3D;1&amp;t&#x3D;abc\"");
    assertThat(sent.textBody()).contains("654321");
    assertThat(logged.subject()).isEqualTo("Code [hidden]");
    assertThat(logged.htmlBody()).contains("<a href=\"[hidden]\">W1AW</a>");
    assertThat(logged.subject()).doesNotContain("123456", "654321", "reset");
    assertThat(logged.htmlBody()).doesNotContain("123456", "654321", "reset");
    assertThat(logged.textBody()).doesNotContain("123456", "654321", "reset");
  }

  @Test
  void AC9_wrapsBothBodiesInTheLayout() {
    EmailBody email = renderer.render(GREETING, LAYOUT, Map.of("callsign", "W1AW"));

    assertThat(email.htmlBody())
        .isEqualTo("<html><title>Hello W1AW</title><p>Hello W1AW</p></html>");
    assertThat(email.textBody()).isEqualTo("Hello W1AW\n-- NCM");
  }

  @Test
  void subjectIsAlwaysOneLine() {
    EmailBody email = renderer.render(GREETING, LAYOUT, Map.of("callsign", "W1AW\r\nBcc: x"));

    assertThat(email.subject()).isEqualTo("Hello W1AW Bcc: x");
  }

  @Test
  void missingValueIsRefusedWithCode() {
    assertThatThrownBy(() -> renderer.render(GREETING, LAYOUT, Map.of()))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EMAIL_TEMPLATE_VALUE_MISSING");
  }

  @Test
  void invalidSyntaxIsRefusedWithCode() {
    assertThatThrownBy(() -> renderer.requireValidSyntax("fine", "{{#open}} never closed"))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EMAIL_TEMPLATE_INVALID");
  }
}
