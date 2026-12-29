package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Point;

class CoordinateTextsTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "39.1, -94.5",
        "39.1,-94.5",
        "+39.1 -94.5",
        "39.1° -94.5°",
        "39.1 / -94.5",
        "39.1N 94.5W",
        "39.1° N, 94.5° W",
        "N39.1 W94.5",
        "n 39.1, w 94.5",
        "39°6'N 94°30'W",
        "39 6 N 94 30 W",
        "39°6'0\"N 94°30'0\"W",
        "39°06′00″N, 94°30′00″W",
        "39 6 0 N, 94 30 0 W",
        "N39 6.0 W94 30.0",
        "N 39° 6.000' W 94° 30.000'",
        "39°6'0''N94°30'0''W",
      })
  void A24_AC9_readsEveryUsualWayToWriteCoordinates(String text) {
    Point point = CoordinateTexts.parse(text).orElseThrow();

    assertThat(point.getY()).isCloseTo(39.1, within(0.0000001));
    assertThat(point.getX()).isCloseTo(-94.5, within(0.0000001));
  }

  @Test
  void A24_AC9_southAndEastWorkToo() {
    Point point = CoordinateTexts.parse("33°51'36\"S 151°12'36\"E").orElseThrow();

    assertThat(point.getY()).isCloseTo(-33.86, within(0.0000001));
    assertThat(point.getX()).isCloseTo(151.21, within(0.0000001));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "39.1",
        "39.1, -94.5, 300",
        "39.1, -94.5 Kansas City",
        "64081 64082",
        "39°75'N 94°30'W",
        "39.1N 94.5N",
        "39.1W 94.5N",
        "39.1N -94.5W",
        "100 Main St",
        "100 N 200 W, Provo UT",
        "FM 18, Austin TX",
      })
  void A24_AC9_anythingElseIsNotCoordinates(String text) {
    assertThat(CoordinateTexts.parse(text)).isEmpty();
  }

  @Test
  void A24_AC9_longTextIsReadQuickly() {
    for (String part : new String[] {"1", "1 ", " ", "1.", "1°", "1 1 1 N"}) {
      String text = "1" + part.repeat(500).substring(0, 499) + "x";

      assertThat(
              assertTimeoutPreemptively(Duration.ofSeconds(1), () -> CoordinateTexts.parse(text)))
          .isEmpty();
    }
  }
}
