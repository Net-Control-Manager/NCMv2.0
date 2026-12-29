package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether something has the form of a what3words address in any language, with or without {@code
 * ///} (spec A2.4 AC2). Only what3words knows whether the address exists.
 */
public final class What3WordsValidator {

  /** Far longer than any real address. The pattern needs stack space for every letter. */
  private static final int MAX_LENGTH = 200;

  // The official pattern of what3words. Some languages use up to 4 words between two separators.
  // The possessive quantifiers (++) never try a second way to read the same text.
  private static final String SEPARATOR = "[.｡。･・︒។։။۔።।]";
  private static final String WORD = "(?:\\p{L}\\p{M}*+)++";
  private static final String WORDS = WORD + "(?:[ \\u00A0]" + WORD + "){1,3}+";
  private static final Pattern WHAT3WORDS =
      Pattern.compile("/*+(?:" + threeOf(WORD) + "|" + threeOf(WORDS) + ")");

  private What3WordsValidator() {}

  public static boolean isValid(String what3words) {
    return what3words != null
        && what3words.length() <= MAX_LENGTH
        && WHAT3WORDS.matcher(what3words).matches();
  }

  private static String threeOf(String part) {
    return String.join(SEPARATOR, part, part, part);
  }
}
