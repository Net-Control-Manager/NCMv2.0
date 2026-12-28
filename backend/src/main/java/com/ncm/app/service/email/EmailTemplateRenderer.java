package com.ncm.app.service.email;

import com.ncm.app.dto.email.RenderedEmail;
import com.ncm.app.exception.BusinessRuleException;
import com.samskivert.mustache.BasicCollector;
import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.MustacheException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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

  private final Mustache.Compiler htmlCompiler = compiler(true);
  private final Mustache.Compiler textCompiler = compiler(false);

  /** Renders the template's parts with the values, then wraps each body in the layout. */
  RenderedEmail render(TemplateText template, LayoutText layout, Map<String, ?> values) {
    String subject = singleLine(renderText(template.subject(), values));
    String htmlBody = renderHtml(template.html(), values);
    String textBody = renderText(template.text(), values);
    return new RenderedEmail(
        subject,
        renderHtml(layout.html(), Map.of(SUBJECT, subject, BODY, htmlBody)),
        renderText(layout.text(), Map.of(SUBJECT, subject, BODY, textBody)));
  }

  /** Refuses Mustache that doesn't parse, before it is saved. */
  void requireValidSyntax(String... templates) {
    for (String template : templates) {
      try {
        htmlCompiler.compile(template);
      } catch (MustacheException exception) {
        throw new BusinessRuleException(TEMPLATE_INVALID, exception.getMessage());
      }
    }
  }

  private String renderHtml(String template, Map<String, ?> values) {
    return execute(htmlCompiler, template, values);
  }

  private String renderText(String template, Map<String, ?> values) {
    return execute(textCompiler, template, values);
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

  private static Mustache.Compiler compiler(boolean escapeHtml) {
    return Mustache.compiler().escapeHTML(escapeHtml).withCollector(new MapOnlyCollector());
  }

  record TemplateText(String subject, String html, String text) {}

  record LayoutText(String html, String text) {}

  private static final class MapOnlyCollector extends BasicCollector {
    @Override
    public <K, V> Map<K, V> createFetcherCache() {
      return new ConcurrentHashMap<>();
    }
  }
}
