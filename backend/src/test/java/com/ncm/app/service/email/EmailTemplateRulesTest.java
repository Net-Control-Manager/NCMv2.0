package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.email.EmailTemplateRenderer.LayoutText;
import com.ncm.app.service.email.EmailTemplateRenderer.TemplateText;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailTemplateRulesTest {

  private static final String INVALID = "EMAIL_TEMPLATE_INVALID";
  private static final String UNKNOWN = "EMAIL_TEMPLATE_VALUE_MISSING";
  private static final Map<String, ?> SAMPLES =
      Map.of(
          "link",
          "https://ncm.example/sample-link",
          "count",
          2,
          "isShortened",
          true,
          "stations",
          List.of(Map.of("callsign", "N0CALL")));

  private final EmailTemplateRenderer renderer = new EmailTemplateRenderer();

  @ParameterizedTest
  @ValueSource(
      strings = {
        "no value",
        "{{link}} {{ count }}",
        "{{#stations}}{{callsign}} of {{count}}{{/stations}}{{^stations}}none{{/stations}}",
        "{{#isShortened}}more{{/isShortened}}{{^isShortened}}all{{/isShortened}}",
        "{{! a comment }}",
        "<style>@media print{a{color:red}}</style>"
      })
  void AC26_allowsTheValuesOfTheTemplate(String text) {
    check(text);
  }

  /** The last ones are in parts that the preview's sample values don't show. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{lnk}}",
        "{{Link}}",
        "{{callsign}}",
        "{{link.class.name}}",
        "{{this}}",
        "{{.}}",
        "{{#statoins}}x{{/statoins}}",
        "{{#stations}}{{reason}}{{/stations}}",
        "{{^isShortened}}{{lnk}}{{/isShortened}}",
        "{{^stations}}{{callsign}}{{/stations}}"
      })
  void AC26_refusesAValueThatTheTemplateDoesNotHave(String text) {
    expectRefused(text, UNKNOWN);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{#stations}}", "{{/stations}}", "{{#stations}}{{/link}}", "{{link", "{{link}", "{{",
        "{{}}", "{{ }}", "{{#}}x{{/}}", "{{=}}", "{{stations}}", "{{isShortened}}",
        "{{#link}}x{{/link}}", "{{^count}}x{{/count}}"
      })
  void AC26_refusesWrongSyntax(String text) {
    assertThatThrownBy(() -> check(text)).isInstanceOf(BusinessRuleException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"{{>name}}", "{{> link}}", "{{<name}}{{/name}}", "{{$name}}x{{/name}}"})
  void AC26_refusesToIncludeAnotherTemplate(String text) {
    expectRefused(text, INVALID);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{{link}}}",
        "{{&link}}",
        "{{ & link }}",
        "{{^isShortened}}{{{link}}}{{/isShortened}}",
        "{{=<% %>=}}<%&link%>",
        "{{=<% %>=}}<%link%>"
      })
  void AC26_refusesToSkipTheEscaping(String text) {
    expectRefused(text, INVALID);
  }

  @ParameterizedTest
  @CsvSource({"no link,{{link}},HTML", "{{link}},{{! {{link}} }},plain text"})
  void AC26_refusesToRemoveAValueWithoutWhichTheEmailIsUseless(
      String html, String text, String part) {
    TemplateText template = new TemplateText("Subject", html, text);

    assertThatThrownBy(
            () -> EmailTemplateRules.requireAllowedTags(template, SAMPLES, List.of("link")))
        .hasMessageContaining(part)
        .hasMessageContaining("{{link}}")
        .extracting("code")
        .isEqualTo("EMAIL_TEMPLATE_VALUE_REQUIRED");
  }

  @ParameterizedTest
  @CsvSource({
    "{{{subject}}}{{{body}}}," + INVALID,
    "{{&subject}}{{{body}}}," + INVALID,
    "{{{body}}}{{>name}}," + INVALID,
    "{{{body}}}{{#footer}}x{{/footer}}," + UNKNOWN,
    "{{body}},EMAIL_LAYOUT_BODY_MISSING"
  })
  void AC26_refusesOtherTagsInTheLayout(String html, String code) {
    LayoutText layout = new LayoutText(html, "{{{body}}}");

    assertThatThrownBy(() -> EmailTemplateRules.requireAllowedTags(layout))
        .extracting("code")
        .isEqualTo(code);
  }

  @Test
  void AC26_allowsTheBodyAndTheSubjectInTheLayout() {
    LayoutText layout = new LayoutText("{{subject}}{{{ body }}}", "{{{body}}}");

    EmailTemplateRules.requireAllowedTags(layout);

    assertThat(renderer.renderSampleEmail(layout).htmlBody()).contains("<p>The content");
  }

  /** As the service does it. What passes must also render. */
  private void check(String text) {
    renderer.requireValidSyntax(text);
    TemplateText template = new TemplateText("Subject", text, text);
    EmailTemplateRules.requireAllowedTags(template, SAMPLES, List.of());
    renderer.render(template, new LayoutText("{{{body}}}", "{{{body}}}"), SAMPLES);
  }

  private void expectRefused(String text, String code) {
    assertThatThrownBy(() -> check(text)).extracting("code").isEqualTo(code);
  }
}
