package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether free text has only characters that a person can have typed on purpose. Control characters
 * can hide something in a list or a log, and the database refuses one of them. Others turn the
 * direction of the text around, so that it reads as something else. Other invisible characters are
 * allowed beside visible ones, because some languages and emojis need them.
 */
public final class PlainTextValidator {

  /** All control characters, other separators of lines, and what changes the direction. */
  private static final String HARMFUL =
      "\\p{Cc}\\u2028\\u2029\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069";

  private static final Pattern HARMFUL_IN_LINE = Pattern.compile("[" + HARMFUL + "]");
  private static final Pattern HARMFUL_IN_TEXT = Pattern.compile("[" + HARMFUL + "&&[^\\r\\n\\t]]");

  /** Not only spaces, accents without a letter, and the letters and signs that look empty. */
  private static final Pattern VISIBLE =
      Pattern.compile("[^\\p{C}\\p{Z}\\p{M}\\u115F\\u1160\\u3164\\uFFA0\\u2800]");

  private PlainTextValidator() {}

  /** One line with something to read in it. */
  public static boolean isLine(String text) {
    return text != null
        && VISIBLE.matcher(text).find()
        && !HARMFUL_IN_LINE.matcher(text.strip()).find();
  }

  /** What is left without the characters that {@link #isText} refuses. */
  public static String withoutHarmful(String text) {
    return HARMFUL_IN_TEXT.matcher(text).replaceAll("");
  }

  /** Any number of lines, also an empty text. */
  public static boolean isText(String text) {
    return text != null && !HARMFUL_IN_TEXT.matcher(text).find();
  }
}
