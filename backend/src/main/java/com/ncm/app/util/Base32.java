package com.ncm.app.util;

import java.math.BigInteger;

/** Base32 text (RFC 4648) for values that people type: only A to Z and 2 to 7, with no 0 or 1. */
public final class Base32 {

  private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  private static final int BITS_PER_CHARACTER = 5;

  private Base32() {}

  /** The number of bytes must be a multiple of 5, so the text needs no padding. */
  public static String encode(byte[] bytes) {
    if (bytes.length % BITS_PER_CHARACTER != 0) {
      throw new IllegalArgumentException("The number of bytes must be a multiple of 5");
    }
    BigInteger bits = new BigInteger(1, bytes);
    StringBuilder text = new StringBuilder();
    for (int shift = bytes.length * Byte.SIZE - BITS_PER_CHARACTER;
        shift >= 0;
        shift -= BITS_PER_CHARACTER) {
      text.append(ALPHABET.charAt(bits.shiftRight(shift).intValue() & (ALPHABET.length() - 1)));
    }
    return text.toString();
  }
}
