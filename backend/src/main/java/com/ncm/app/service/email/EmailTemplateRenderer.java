package com.ncm.app.service.email;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.exception.BusinessRuleException;
import com.samskivert.mustache.BasicCollector;
import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.MustacheException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Renders Mustache email templates (spec A1.3 §7.2). Values in HTML are escaped. Values are looked
 * up only as map keys, never as methods or fields, so an Admin-edited template can't reach into the
 * Java objects behind them.
 */
@Component
class EmailTemplateRenderer {

  static final String TEMPLATE_INVALID = "EMAIL_TEMPLATE_INVALID";
  static final String VALUE_MISSING = "EMAIL_TEMPLATE_VALUE_MISSING";

  private static final String BODY = "body";
  private static final String SUBJECT = "subject";
  private static final String HIDDEN = "[hidden]";

  private static final TemplateText SAMPLE =
      new TemplateText(
          "Subject of the email",
          "<p>The content of the email appears here.</p>",
          "The content of the email appears here.");

  private static final Compilers REVEALING = compilers(SecretValue::value);
  private static final Compilers HIDING = compilers(secret -> HIDDEN);

  /** Renders the email as it is sent, with every {@link SecretValue} filled in. */
  EmailBody render(TemplateText template, LayoutText layout, Map<String, ?> values) {
    return render(REVEALING, template, layout, values);
  }

  /** Renders the email as it is logged, with every {@link SecretValue} hidden (A1.3 AC18). */
  EmailBody renderForLog(TemplateText template, LayoutText layout, Map<String, ?> values) {
    return render(HIDING, template, layout, values);
  }

  /** Renders the template's parts with the values, then wraps each body in the layout. */
  private static EmailBody render(
      Compilers compilers, TemplateText template, LayoutText layout, Map<String, ?> values) {
    String subject = singleLine(execute(compilers.text(), template.subject(), values));
    String htmlBody = execute(compilers.html(), template.html(), values);
    String textBody = execute(compilers.text(), template.text(), values);
    return new EmailBody(
        subject,
        execute(compilers.html(), layout.html(), Map.of(SUBJECT, subject, BODY, htmlBody)),
        execute(compilers.text(), layout.text(), Map.of(SUBJECT, subject, BODY, textBody)));
  }

  /** Refuses Mustache that doesn't parse, before it is saved. */
  void requireValidSyntax(String... templates) {
    for (String template : templates) {
      try {
        HIDING.html().compile(template);
      } catch (MustacheException exception) {
        throw new BusinessRuleException(TEMPLATE_INVALID, exception.getMessage());
      } catch (StringIndexOutOfBoundsException exception) {
        // The library's answer to a tag without a name.
        throw new BusinessRuleException(TEMPLATE_INVALID, "There is a {{ }} without a name.");
      }
    }
  }

  /**
   * Shows the layout around a made-up email. Refuses a layout that would lose or escape the body,
   * or that can't render (A1.3 AC9).
   */
  EmailBody renderSampleEmail(LayoutText layout) {
    EmailBody rendered = render(SAMPLE, layout, Map.of());
    if (!rendered.htmlBody().contains(SAMPLE.html())
        || !rendered.textBody().contains(SAMPLE.text())) {
      throw EmailTemplateRules.layoutBodyMissing();
    }
    return rendered;
  }

  private static String execute(
      Mustache.Compiler compiler, String template, Map<String, ?> values) {
    try {
      return compiler.compile(template).execute(values);
    } catch (MustacheException.Context exception) {
      throw new BusinessRuleException(VALUE_MISSING, exception.getMessage());
    } catch (MustacheException exception) {
      throw new BusinessRuleException(TEMPLATE_INVALID, exception.getMessage());
    }
  }

  /** A line break in a subject could start a new mail header. */
  private static String singleLine(String subject) {
    return subject.replaceAll("\\R", " ").strip();
  }

  private static Compilers compilers(Function<SecretValue, String> secretText) {
    Mustache.Compiler compiler =
        Mustache.compiler()
            .withCollector(new MapOnlyCollector())
            .withFormatter(value ->
                value instanceof SecretValue secret
                    ? secretText.apply(secret)
                    : String.valueOf(value));
    return new Compilers(compiler.escapeHTML(true), compiler.escapeHTML(false));
  }

  private record Compilers(Mustache.Compiler html, Mustache.Compiler text) {}

  record TemplateText(String subject, String html, String text) {}

  record LayoutText(String html, String text) {}

  private static final class MapOnlyCollector extends BasicCollector {
    @Override
    public <K, V> Map<K, V> createFetcherCache() {
      return new ConcurrentHashMap<>();
    }
  }
}
