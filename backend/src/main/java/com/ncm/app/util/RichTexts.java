package com.ncm.app.util;

import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.util.validators.PlainTextValidator;
import java.util.regex.Pattern;
import org.jsoup.helper.ValidationException;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

/** HTML with the few kinds of formatting that NCM's editor offers (spec A3.5 AC3, AC4). */
public final class RichTexts {

  /** No attributes at all. {@code RICH_TEXT_EXTENSIONS} in the frontend must offer the same. */
  private static final Safelist ALLOWED =
      Safelist.none().addTags("p", "br", "strong", "em", "u", "h3", "h4", "ul", "ol", "li");

  /** Elements inside each other. Lists that are nested deeper than this become flat. */
  private static final int MAX_DEPTH = 100;

  private static final int MAX_PASSES = 5;
  private static final Pattern HALF_CHARACTER = Pattern.compile("\\p{Cs}");

  private RichTexts() {}

  /**
   * Keeps only the allowed formatting. Of a script, a style or a picture nothing stays, and of
   * other elements only the text in them.
   *
   * <p>Elements that may not stand inside each other are put right only when the result is read
   * again. So this is repeated until nothing changes: what is stored is what a browser makes of it.
   */
  public static String clean(String html) {
    String cleaned = cleanOnce(html);
    String previous = html;
    for (int pass = 1; pass < MAX_PASSES && !cleaned.equals(previous); pass++) {
      previous = cleaned;
      cleaned = cleanOnce(previous);
    }
    return cleaned;
  }

  /** Whether there is something to read in it, and not only formatting, spaces and empty lines. */
  public static boolean hasContent(String html) {
    return PlainTextValidator.isLine(parse(html).text());
  }

  private static String cleanOnce(String html) {
    Document document = new Cleaner(ALLOWED).clean(parse(html));
    document
        .selectStream("*")
        .flatMap(element -> element.textNodes().stream())
        .forEach(RichTexts::removeHiddenCharacters);
    document.outputSettings().prettyPrint(false);
    return document.body().html();
  }

  /** Here and not in the HTML, where they can also be written as a number such as {@code &#1;}. */
  private static void removeHiddenCharacters(TextNode node) {
    String text = PlainTextValidator.withoutHarmful(node.getWholeText());
    node.text(HALF_CHARACTER.matcher(text).replaceAll(""));
  }

  /** jsoup fails on some texts with wrong end tags that are nested deeper than its limit. */
  private static Document parse(String html) {
    try {
      return Parser.htmlParser().setMaxDepth(MAX_DEPTH).parseInput(html, "");
    } catch (ValidationException | IndexOutOfBoundsException _) {
      throw new BusinessRuleException(
          "TEXT_NOT_READABLE", "NCM can't read the formatting of this text. Simplify it.");
    }
  }
}
