package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlainTextValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"Test Club", " Küste/7 (club) ", "東京", "a", "👩\u200D🚒", "می\u200Cخواهم"})
  void A32_AC3_acceptsOneLineOfAnyLanguage(String text) {
    assertThat(PlainTextValidator.isLine(text)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"", " ", "\u2003", "a\nb", "a\tb", "a\u0000b", "a\u001bb", "a\u007fb", "a\u0085b"})
  void A32_AC3_aLineIsNeitherEmptyNorHasControlCharacters(String text) {
    assertThat(PlainTextValidator.isLine(text)).isFalse();
  }

  /** Spaces without width, signs that look empty, and an accent without a letter. */
  @ParameterizedTest
  @ValueSource(strings = {"\u200B", "\u200B \u2060", "\u3164", "\u2800", "\u00AD", "\u0301"})
  void A32_AC3_aLineHasSomethingToSee(String text) {
    assertThat(PlainTextValidator.isLine(text)).isFalse();
  }

  /** They can make a text read as something else. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a\u202Eb",
        "a\u202Ab",
        "a\u2066b",
        "a\u2069b",
        "a\u200Fb",
        "a\u061Cb",
        "a\u2028b"
      })
  void A32_AC3_nothingTurnsTheDirectionOfTheTextOrEndsItsLine(String text) {
    assertThat(PlainTextValidator.isLine(text)).isFalse();
    assertThat(PlainTextValidator.isText(text)).isFalse();
  }

  @Test
  void A32_AC3_aTextMayHaveLineBreaksAndTabsButNoOtherControlCharacters() {
    assertThat(PlainTextValidator.isText("one\r\n\ttwo\n")).isTrue();
    assertThat(PlainTextValidator.isText("")).isTrue();
    assertThat(PlainTextValidator.isText("a\u0000b")).isFalse();
    assertThat(PlainTextValidator.isText("a\u001bb")).isFalse();
  }

  @Test
  void nothingIsNoText() {
    assertThat(PlainTextValidator.isLine(null)).isFalse();
    assertThat(PlainTextValidator.isText(null)).isFalse();
  }
}
