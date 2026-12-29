package com.ncm.app.util.validators;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class GridSquareValidatorTest {

  @ParameterizedTest
  @ValueSource(strings = {"EM28", "em28", "EM28qx", "EM28QX", "FN31PR21", "AA00AA00", "RR99XX99"})
  void A24_AC2_accepts4Or6Or8Characters(String gridSquare) {
    assertThat(GridSquareValidator.isValid(gridSquare)).isTrue();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "EM",
        "EM2",
        "EM28Q",
        "EM28QX1",
        "EM28QX12AB",
        "SM28",
        "ES28",
        "EM28YX",
        "EM28QY",
        "2828",
        "EMQX",
        " EM28",
        "EM28 ",
        "EM28\n",
        "EM 28",
        "EM28QXAB",
        "ＥＭ28",
        "EM２８",
      })
  void A24_AC2_refusesAnythingElse(String gridSquare) {
    assertThat(GridSquareValidator.isValid(gridSquare)).isFalse();
  }
}
