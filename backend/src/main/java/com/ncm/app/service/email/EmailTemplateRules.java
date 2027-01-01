package com.ncm.app.service.email;

import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.email.EmailTemplateRenderer.LayoutText;
import com.ncm.app.service.email.EmailTemplateRenderer.TemplateText;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Which Mustache tags an Admin may use in an email (spec A2.7 AC26). Rendering with sample values
 * isn't enough to find a mistake: it skips parts that depend on a value, and a misspelled section
 * is silently left out. So this looks at every tag. The syntax itself must have been checked
 * before.
 */
final class EmailTemplateRules {

  static final String LAYOUT_BODY_MISSING = "EMAIL_LAYOUT_BODY_MISSING";
  static final String VALUE_REQUIRED = "EMAIL_TEMPLATE_VALUE_REQUIRED";

  /** Like the Mustache library, a tag ends at the first closing braces. */
  private static final Pattern TAG = Pattern.compile("\\{\\{(.*?)}}", Pattern.DOTALL);

  private static final Pattern LAYOUT_BODY = Pattern.compile("\\{\\{\\{\\s*body\\s*}}}");
  private static final Map<String, ?> LAYOUT_VALUES = Map.of("subject", "Subject");

  private EmailTemplateRules() {}

  /**
   * Refuses tags that could fail when the email is sent, and a template that lost a value without
   * which the email is useless.
   */
  static void requireAllowedTags(
      TemplateText template, Map<String, ?> sampleValues, List<String> requiredValues) {
    requireKnownValues(template.subject(), sampleValues);
    requireShown(requiredValues, requireKnownValues(template.html(), sampleValues), "HTML");
    requireShown(requiredValues, requireKnownValues(template.text(), sampleValues), "plain text");
  }

  /** Only the body may be unescaped, because it is escaped already. */
  static void requireAllowedTags(LayoutText layout) {
    if (!LAYOUT_BODY.matcher(layout.html()).find() || !LAYOUT_BODY.matcher(layout.text()).find()) {
      throw layoutBodyMissing();
    }
    requireKnownValues(LAYOUT_BODY.matcher(layout.html()).replaceAll(" "), LAYOUT_VALUES);
    requireKnownValues(LAYOUT_BODY.matcher(layout.text()).replaceAll(" "), LAYOUT_VALUES);
  }

  static BusinessRuleException layoutBodyMissing() {
    return new BusinessRuleException(
        LAYOUT_BODY_MISSING, "Both layouts must contain the email's content: {{{body}}}.");
  }

  private static void requireShown(List<String> required, Set<String> shown, String part) {
    required.stream()
        .filter(name -> !shown.contains(name))
        .findFirst()
        .ifPresent(name -> {
          throw new BusinessRuleException(
              VALUE_REQUIRED,
              "The %s must contain {{%s}}. Without it, the email is useless."
                  .formatted(part, name));
        });
  }

  /** Returns the names of the values that the template shows. */
  private static Set<String> requireKnownValues(String template, Map<String, ?> values) {
    if (TAG.matcher(template).replaceAll("").contains("{{")) {
      throw invalid("A {{ has no }} after it.");
    }
    Deque<Map<?, ?>> scopes = new ArrayDeque<>(List.of(values));
    Set<String> shown = new HashSet<>();
    TAG.matcher(template)
        .results()
        .map(tag -> tag.group(1).strip())
        .forEach(tag -> readTag(tag, scopes, shown));
    return shown;
  }

  /**
   * @param scopes the values that can be used at this place, the innermost section first
   */
  private static void readTag(String tag, Deque<Map<?, ?>> scopes, Set<String> shown) {
    String name = tag.substring(1).strip();
    switch (tag.charAt(0)) {
      case '!' -> {}
      case '#' -> scopes.push(valuesInSection(name, scopes));
      case '^' -> {
        valuesInSection(name, scopes);
        scopes.push(Map.of());
      }
      case '/' -> scopes.pop();
      case '{', '&' ->
          throw invalid("Write {{name}} with two braces and without &, so that NCM escapes it.");
      case '=' -> throw invalid("The braces {{ }} can't be replaced by other characters.");
      case '>', '<', '$' ->
          throw invalid("{{%s}} isn't possible: an email can't include another.".formatted(tag));
      default -> {
        requireSingleValue(tag, scopes);
        shown.add(tag);
      }
    }
  }

  /** For a list, the values of each entry. A yes/no value adds none. */
  private static Map<?, ?> valuesInSection(String name, Deque<Map<?, ?>> scopes) {
    return switch (requireValue(name, scopes)) {
      case List<?> entries when entries.getFirst() instanceof Map<?, ?> entry -> entry;
      case Boolean ignored -> Map.of();
      default -> throw invalid("{{#%s}} isn't possible: write {{%s}}.".formatted(name, name));
    };
  }

  private static void requireSingleValue(String name, Deque<Map<?, ?>> scopes) {
    Object value = requireValue(name, scopes);
    if (value instanceof List || value instanceof Boolean) {
      throw invalid(
          "{{%s}} isn't possible: write {{#%s}} ... {{/%s}}.".formatted(name, name, name));
    }
  }

  private static Object requireValue(String name, Deque<Map<?, ?>> scopes) {
    return scopes.stream()
        .filter(values -> values.containsKey(name))
        .findFirst()
        .<Object>map(values -> values.get(name))
        .orElseThrow(() ->
            new BusinessRuleException(
                EmailTemplateRenderer.VALUE_MISSING,
                "There is no value \"%s\" at this place.".formatted(name)));
  }

  private static BusinessRuleException invalid(String message) {
    return new BusinessRuleException(EmailTemplateRenderer.TEMPLATE_INVALID, message);
  }
}
