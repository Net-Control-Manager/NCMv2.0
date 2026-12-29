package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.locationtech.jts.geom.Point;

class CoordinatesTest {

  @Test
  void A24_AC7_theLongitudeIsXAndTheLatitudeIsYLikeInPostGis() {
    Point point = Coordinates.toPoint(39.0997, -94.5786);

    assertThat(point.getX()).isEqualTo(-94.5786);
    assertThat(point.getY()).isEqualTo(39.0997);
    assertThat(point.getSRID()).isEqualTo(4326);
  }

  @ParameterizedTest
  @CsvSource({
    "90, 180, true",
    "-90, -180, true",
    "90.1, 0, false",
    "-90.1, 0, false",
    "0, 180.1, false",
    "0, -180.1, false",
    "NaN, 0, false",
  })
  void A24_AC9_knowsWhichCoordinatesExist(double latitude, double longitude, boolean exists) {
    assertThat(Coordinates.areInRange(Coordinates.toPoint(latitude, longitude))).isEqualTo(exists);
  }
}
