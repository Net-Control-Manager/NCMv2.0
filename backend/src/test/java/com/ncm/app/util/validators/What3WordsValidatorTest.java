package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class What3WordsValidatorTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "filled.count.soap",
        "///filled.count.soap",
        "Filled.Count.Soap",
        "größe.übung.straße",
        "дерево.окно.стол",
        "こくさい。ていか。かざす",
        "डोलने.पीसना.संभाला",
        "nhà cửa.con đường.cây xanh",
      })
  void A24_AC2_acceptsThreeWordsInAnyLanguage(String what3words) {
    assertThat(What3WordsValidator.isValid(what3words)).isTrue();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "filled.count",
        "filled.count.soap.more",
        "filled..soap",
        "filled count soap",
        "filled.count.soap ",
        "filled.count.soap\n",
        "filled.count.s0ap",
        "39.0997.-94",
        "///",
        "https://w3w.co/filled.count.soap",
      })
  void A24_AC2_refusesAnythingElse(String what3words) {
    assertThat(What3WordsValidator.isValid(what3words)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(ints = {200, 201, 100_000})
  void A24_AC2_longTextIsRefusedQuickly(int length) {
    for (String part : new String[] {"a", "/", "a ", "a.", "a\u0301"}) {
      String text = part.repeat(length).substring(0, length - 1) + "1";

      assertThat(
              assertTimeoutPreemptively(
                  Duration.ofSeconds(1), () -> What3WordsValidator.isValid(text)))
          .isFalse();
    }
  }
}
