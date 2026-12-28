package com.ncm;

import com.eatthepath.otp.TimeBasedOneTimePasswordGenerator;
import java.math.BigInteger;
import java.security.InvalidKeyException;
import java.time.Instant;
import java.util.Arrays;
import javax.crypto.spec.SecretKeySpec;

/** A person's authenticator app, set up by typing in the secret that the app showed. */
public record AuthenticatorApp(String secret) {

  private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  private static final int SECRET_BYTES = 20;
  private static final int STEP_SECONDS = 30;

  public String code() {
    return codeAt(Instant.now());
  }

  /** The app accepts it already, because clocks may differ by one step. */
  public String nextCode() {
    return codeAt(Instant.now().plusSeconds(STEP_SECONDS));
  }

  private String codeAt(Instant time) {
    try {
      return new TimeBasedOneTimePasswordGenerator()
          .generateOneTimePasswordString(new SecretKeySpec(secretBytes(), "HmacSHA1"), time);
    } catch (InvalidKeyException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private byte[] secretBytes() {
    BigInteger bits =
        secret
            .chars()
            .mapToObj(character -> BigInteger.valueOf(BASE32.indexOf(character)))
            .reduce(BigInteger.ZERO, (sum, value) -> sum.shiftLeft(5).add(value));
    byte[] withoutLeadingZeros = bits.toByteArray();
    byte[] bytes = new byte[SECRET_BYTES + 1];
    System.arraycopy(
        withoutLeadingZeros,
        0,
        bytes,
        bytes.length - withoutLeadingZeros.length,
        withoutLeadingZeros.length);
    return Arrays.copyOfRange(bytes, 1, bytes.length);
  }
}
