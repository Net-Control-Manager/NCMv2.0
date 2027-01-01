package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether free text has only characters that a person can have typed on purpose. Control characters
 * can hide something in a list or a log, and the database refuses one of them.
 */
public final class PlainTextValidator {

  private static final Pattern CONTROL_CHARACTER = Pattern.compile("\\p{Cntrl}");
  private static final Pattern OTHER_THAN_LINE_BREAK_OR_TAB =
      Pattern.compile("[\\p{Cntrl}&&[^\\r\\n\\t]]");

  private PlainTextValidator() {}

  /** One line with something to read in it. */
  public static boolean isLine(String text) {
    return text != null && !text.isBlank() && !CONTROL_CHARACTER.matcher(text.strip()).find();
  }

  /** Any number of lines, also an empty text. */
  public static boolean isText(String text) {
    return text != null && !OTHER_THAN_LINE_BREAK_OR_TAB.matcher(text).find();
  }
}
