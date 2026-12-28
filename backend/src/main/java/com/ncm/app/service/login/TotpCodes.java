package com.ncm.app.service.login;

import com.eatthepath.otp.TimeBasedOneTimePasswordGenerator;
import java.security.InvalidKeyException;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.stream.LongStream;
import javax.crypto.spec.SecretKeySpec;

/** Finds which 30-second step a TOTP code belongs to (RFC 6238). */
final class TotpCodes {

  private static final TimeBasedOneTimePasswordGenerator GENERATOR =
      new TimeBasedOneTimePasswordGenerator();
  private static final long STEP_SECONDS = GENERATOR.getTimeStep().toSeconds();

  private TotpCodes() {}

  /** Accepts one step either way, for clocks that differ (spec A2.1 AC9). */
  static OptionalLong matchingStep(byte[] secret, String code, Instant now) {
    long currentStep = now.getEpochSecond() / STEP_SECONDS;
    return LongStream.rangeClosed(currentStep - 1, currentStep + 1)
        .filter(step -> isCodeOfStep(secret, code, step))
        .findFirst();
  }

  private static boolean isCodeOfStep(byte[] secret, String code, long step) {
    try {
      return GENERATOR.validateOneTimePassword(
          new SecretKeySpec(secret, GENERATOR.getAlgorithm()),
          Instant.ofEpochSecond(step * STEP_SECONDS),
          code);
    } catch (InvalidKeyException exception) {
      throw new IllegalStateException("A TOTP secret can't be used as a key", exception);
    }
  }
}
