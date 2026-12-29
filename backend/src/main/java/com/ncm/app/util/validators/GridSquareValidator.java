package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether something has the form of a Maidenhead grid square of 4, 6 or 8 characters (A2.4 AC2).
 */
public final class GridSquareValidator {

  private static final Pattern GRID_SQUARE =
      Pattern.compile("[A-R]{2}[0-9]{2}(?:[A-X]{2}(?:[0-9]{2})?)?", Pattern.CASE_INSENSITIVE);

  private GridSquareValidator() {}

  public static boolean isValid(String gridSquare) {
    return gridSquare != null && GRID_SQUARE.matcher(gridSquare).matches();
  }
}
