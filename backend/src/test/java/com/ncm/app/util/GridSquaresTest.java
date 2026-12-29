package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.ncm.app.util.validators.GridSquareValidator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Point;

class GridSquaresTest {

  @ParameterizedTest
  @CsvSource({
    "41.714775, -72.72726, FN31PR",
    "48.14666, 11.60833, JN58TD",
    "-34.91, -56.21166, GF15VC",
    "39.0997, -94.5786, EM29RC",
    "0, 0, JJ00AA",
  })
  void A24_AC8_coordinatesGiveTheRightGridSquare(
      double latitude, double longitude, String gridSquare) {
    assertThat(GridSquares.fromPoint(Coordinates.toPoint(latitude, longitude)))
        .isEqualTo(gridSquare);
  }

  @ParameterizedTest
  @CsvSource({
    "-90, -180, AA00AA",
    "90, 0, JR09AX",
    "-90, 0, JA00AA",
    "0, 180, AJ00AA",
    "0, -180, AJ00AA",
    "90, 180, AR09AX",
    "0, 179.99999, RJ90XA",
  })
  void A24_AC8_alsoAtThePolesAndAt180Degrees(double latitude, double longitude, String gridSquare) {
    assertThat(GridSquares.fromPoint(Coordinates.toPoint(latitude, longitude)))
        .isEqualTo(gridSquare);
  }

  @ParameterizedTest
  @CsvSource({
    "EM28, 38.5, -95.0",
    "EM28QX, 38.979167, -94.625",
    "em28qx, 38.979167, -94.625",
    "FN31PR, 41.729167, -72.708333",
    "FN31PR21, 41.714583, -72.729167",
  })
  void A24_AC7_aGridSquareGivesItsCentre(String gridSquare, double latitude, double longitude) {
    Point center = GridSquares.centerOf(gridSquare);

    assertThat(center.getY()).isCloseTo(latitude, within(0.000001));
    assertThat(center.getX()).isCloseTo(longitude, within(0.000001));
  }

  @ParameterizedTest
  @ValueSource(strings = {"AA00AA", "RR99XX", "EM28QX", "JJ00AA", "IR09MX"})
  void A24_AC8_theCentreIsInItsOwnGridSquare(String gridSquare) {
    assertThat(GridSquareValidator.isValid(gridSquare)).isTrue();
    assertThat(GridSquares.fromPoint(GridSquares.centerOf(gridSquare))).isEqualTo(gridSquare);
  }
}
