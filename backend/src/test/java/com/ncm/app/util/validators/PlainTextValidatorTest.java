package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlainTextValidatorTest {

  @ParameterizedTest
  @ValueSource(strings = {"Test Club", " Küste/7 (club) ", "東京", "a"})
  void A32_AC3_acceptsOneLineOfAnyLanguage(String text) {
    assertThat(PlainTextValidator.isLine(text)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "\u2003", "a\nb", "a\tb", "a\u0000b", "a\u001bb", "a\u007fb"})
  void A32_AC3_aLineIsNeitherEmptyNorHasControlCharacters(String text) {
    assertThat(PlainTextValidator.isLine(text)).isFalse();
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
