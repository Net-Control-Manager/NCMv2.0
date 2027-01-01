package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import com.ncm.app.exception.BusinessRuleException;
import java.time.Duration;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** What is left of a text before it is stored (spec A3.5 AC4). */
class RichTextsTest {

  private static final int MOST_CHARACTERS = 20_000;

  private static final String[] PARTS =
      ("<p> </p> <strong> </strong> <em> </em> <u> </u> <ul> </ul> <li> </li> <ol> </ol> <h3>"
              + " </h3> <br> x &amp; &#1; <table> <td> </table> <b> </b> <div> </div> <svg>"
              + " </svg> <math> <mtext> <a> </a> <select> <button> </button> <style> </style>"
              + " <!-- --> <template> </template>")
          .split(" ");

  /** Everything that the editor can write, in the form in which it writes it. */
  @Test
  void AC4_theAllowedFormattingStaysAsItIs() {
    String text =
        "<h3>Welcome</h3><h4>Tonight</h4><p>This is <strong>W1AW</strong>, <em>the</em> <u>net</u>"
            + "  &amp; &lt;b&gt; &nbsp;\"é\" 👩\u200D🚒<br>Next line</p><p></p>"
            + "<ol><li><p>One</p><ul><li><p><strong><em><u>Two</u></em></strong></p></li></ul>"
            + "</li></ol>";

    assertThat(RichTexts.clean(text)).isEqualTo(text);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      textBlock =
          """
          <p>a<script>alert(1)</script>b</p>                                 | <p>ab</p>
          <p>a<style>p{color:red}</style>b</p>                               | <p>ab</p>
          <p>a<img src=x onerror=alert(1)>b</p>                              | <p>ab</p>
          <p><a href="javascript:alert(1)">link</a></p>                      | <p>link</p>
          <p style="color:red" class=x id=y onclick=alert(1)>a</p>           | <p>a</p>
          <ol start="3" type="a"><li value="2">a</li></ol>                   | <ol><li>a</li></ol>
          <h1>a</h1><h2>b</h2><h5>c</h5><p>d</p>                             | abc<p>d</p>
          <p><b>a</b><i>b</i><s>c</s><code>d</code><span>e</span></p>        | <p>abcde</p>
          <p>a<iframe src="//x.test"><p>b</iframe><object data=x></object>   | <p>a</p>
          <p>a<!-- <b> --><![CDATA[c]]></p>                                  | <p>a</p>
          <form action=//x.test><input value=a><button>b</button></form>     | b
          <P>a<STRONG>b</STRONG></P>                                         | <p>a<strong>b</strong></p>
          <p>a<scr<script>ipt>alert(1)</script></p>                          | <p>aipt&gt;alert(1)</p>
          &lt;script&gt;alert(1)&lt;/script&gt;             | &lt;script&gt;alert(1)&lt;/script&gt;
          """)
  void AC4_everythingElseIsRemoved(String html, String expected) {
    assertThat(RichTexts.clean(html)).isEqualTo(expected);
  }

  /** Texts that turn into something else when a browser reads the cleaned HTML again. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<math><mtext><table><mglyph><style><!--</style><img title=\"--&gt;&lt;img src=1"
            + " onerror=alert(1)&gt;\">",
        "<svg></p><style><a id=\"</style><img src=1 onerror=alert(1)>\">",
        "<noscript><p title=\"</noscript><img src=x onerror=alert(1)>\">",
        "<form><math><mtext></form><form><mglyph><style></math><img src onerror=alert(1)>",
        "<textarea><p>x</textarea><xmp><script>alert(1)</script></xmp>",
        "<title><!--</title><img src=x onerror=alert(1)>--></title>",
        "<select><template><style><!--</select><p id=\"--><img src=x onerror=alert(1)>\">",
        "<p><table><tr><td><p>x</table>",
        "<strong><p>a<strong><p>b</strong>",
        "<plaintext><p>x"
      })
  void AC4_hostileTextHasOnlyAllowedElementsAndStaysAsItIs(String html) {
    assertIsClean(RichTexts.clean(html));
  }

  /** Always the same made-up texts, so that the test can't fail by chance. */
  @Test
  void AC4_cleaningAgainChangesNothingWhateverTheOrderOfTheElements() {
    Random random = new Random(7);

    for (int text = 0; text < 20_000; text++) {
      assertIsClean(RichTexts.clean(madeUpHtml(random, 25)));
    }
  }

  /** jsoup itself fails on these: they are nested too deeply, with wrong end tags. */
  @ParameterizedTest
  @CsvSource({"<template><svg>, 50", "<ul><h3><p><u><br>, 48"})
  void AC4_aTextThatCannotBeReadIsRefusedWithAReason(String part, int count) {
    assertThatExceptionOfType(BusinessRuleException.class)
        .isThrownBy(() -> RichTexts.clean(part.repeat(count)))
        .satisfies(refusal -> assertThat(refusal.getCode()).isEqualTo("TEXT_NOT_READABLE"))
        .withNoCause();
  }

  /** Always the same made-up texts, which reach the deepest nesting. */
  @Test
  void AC4_repeatedPartsAreCleanedOrRefusedButNeverFail() {
    Random random = new Random(7);

    for (int text = 0; text < 20_000; text++) {
      String html = madeUpHtml(random, 6).repeat(1 + random.nextInt(150));
      try {
        assertIsClean(RichTexts.clean(html));
      } catch (BusinessRuleException refusal) {
        assertThat(refusal.getCode()).isEqualTo("TEXT_NOT_READABLE");
      }
    }
  }

  /** Also if they are written as a number, which the browser turns into the character. */
  @Test
  void AC4_hiddenCharactersAreRemoved() {
    assertThat(
            RichTexts.clean("<p>a\u0000b&#1;c\u001bd&#x202e;e\u2066f&#xd800;g\ud800h&#x85;i</p>"))
        .doesNotContain("\u0000", "&#", "\u202e", "\u2066", "\ud800", "\u0085")
        .startsWith("<p>ab")
        .endsWith("h\u2026i</p>");
  }

  /** As long as a request can be. Each of these makes the parser do as much as it can. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<strong>",
        "<ul><li>",
        "<strong><ul><li>",
        "<strong><em><u><p>",
        "<table><td><strong><p>",
        "<table><strong>",
        "<button><strong><p>",
        "<em></strong><p><strong></em>",
        "<b a=",
        "&",
        "<"
      })
  void AC4_aTextIsCleanedQuicklyWhateverIsInIt(String part) {
    String html = part.repeat(MOST_CHARACTERS / part.length());

    String cleaned = assertTimeout(Duration.ofSeconds(1), () -> RichTexts.clean(html));

    assertIsClean(cleaned);
  }

  /** So deep that a browser would have trouble showing it. */
  @Test
  void AC4_listsAreNotNestedWithoutLimit() {
    String cleaned = RichTexts.clean("<ul><li>".repeat(2_000) + "deep");

    assertThat(deepestNesting(cleaned)).isBetween(50, 100);
    assertThat(cleaned).contains("deep");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        " ",
        "<p></p>",
        "<p>&nbsp;<br> \n</p><ul><li><p></p></li></ul>",
        "<p>\u200B\u2060</p>",
        "<p><strong> </strong></p>"
      })
  void AC4_formattingWithoutTextIsEmpty(String html) {
    assertThat(RichTexts.hasContent(html)).isFalse();
  }

  @Test
  void AC4_aTextWithSomethingToReadIsNotEmpty() {
    assertThat(RichTexts.hasContent("<p></p><ul><li><p>one</p></li><li><p>two</p></li></ul>"))
        .isTrue();
  }

  private static String madeUpHtml(Random random, int mostParts) {
    return random
        .ints(1 + random.nextInt(mostParts), 0, PARTS.length)
        .mapToObj(part -> PARTS[part])
        .collect(Collectors.joining());
  }

  private static void assertIsClean(String cleaned) {
    assertThat(cleaned.replaceAll("</?(p|br|strong|em|u|h3|h4|ul|ol|li)>", ""))
        .doesNotContain("<", ">");
    assertThat(RichTexts.clean(cleaned)).isEqualTo(cleaned);
  }

  private static int deepestNesting(String html) {
    int depth = 0;
    int deepest = 0;
    for (String tag : Stream.of(html.split("<")).filter(part -> part.contains(">")).toList()) {
      depth += tag.startsWith("/") ? -1 : 1;
      deepest = Math.max(deepest, depth);
    }
    return deepest;
  }
}
