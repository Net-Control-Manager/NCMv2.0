package com.ncm.app.service.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Uses the published test values of RFC 6238. */
class TotpCodesTest {

  private static final byte[] SECRET = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

  /** The code of the step from 1111111080 up to and including 1111111109. */
  private static final String CODE = "081804";

  private static final long STEP = 37037036;

  @ParameterizedTest
  @ValueSource(longs = {1111111050, 1111111080, 1111111109, 1111111139})
  void AC9_aCodeWorksWithinOneStepEitherWay(long now) {
    assertThat(TotpCodes.matchingStep(SECRET, CODE, Instant.ofEpochSecond(now))).hasValue(STEP);
  }

  @ParameterizedTest
  @ValueSource(longs = {1111111049, 1111111140})
  void AC9_aCodeIsRefusedTwoStepsAway(long now) {
    assertThat(TotpCodes.matchingStep(SECRET, CODE, Instant.ofEpochSecond(now))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "081805", "81804", "0081804", "abcdef"})
  void refusesAnythingElse(String code) {
    assertThat(TotpCodes.matchingStep(SECRET, code, Instant.ofEpochSecond(1111111109))).isEmpty();
  }

  @Test
  void aCodeOfAnotherSecretIsRefused() {
    byte[] otherSecret = "09876543210987654321".getBytes(StandardCharsets.US_ASCII);

    assertThat(TotpCodes.matchingStep(otherSecret, CODE, Instant.ofEpochSecond(1111111109)))
        .isEmpty();
  }
}
