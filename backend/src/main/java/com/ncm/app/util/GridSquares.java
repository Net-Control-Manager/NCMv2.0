package com.ncm.app.util;

import java.util.Locale;
import org.locationtech.jts.geom.Point;

/**
 * Calculates Maidenhead grid squares. The earth is divided into 18 x 18 fields, each field into 10
 * x 10 squares, each square into 24 x 24 subsquares, and each subsquare into 10 x 10 parts. Every
 * pair of characters is one of these steps: first the longitude, then the latitude.
 */
public final class GridSquares {

  private static final int SUBSQUARES_PER_SQUARE = 24;
  private static final int SUBSQUARES_PER_FIELD = 10 * SUBSQUARES_PER_SQUARE;
  private static final int SUBSQUARES_AROUND_THE_EARTH = 18 * SUBSQUARES_PER_FIELD;

  /** The number of parts in each step, from fields to parts of a subsquare. */
  private static final int[] PARTS_PER_STEP = {18, 10, 24, 10};

  private GridSquares() {}

  /** The grid square of 6 characters that a point is in (spec A2.4 AC8). */
  public static String fromPoint(Point point) {
    // 180° east and west are the same line. The North Pole belongs to the top row.
    double longitude = point.getX() == 180 ? -180 : point.getX();
    int x = subsquareIndex(longitude + 180, 360);
    int y = subsquareIndex(point.getY() + 90, 180);
    return ""
        + letter('A', x / SUBSQUARES_PER_FIELD)
        + letter('A', y / SUBSQUARES_PER_FIELD)
        + letter('0', x / SUBSQUARES_PER_SQUARE % 10)
        + letter('0', y / SUBSQUARES_PER_SQUARE % 10)
        + letter('A', x % SUBSQUARES_PER_SQUARE)
        + letter('A', y % SUBSQUARES_PER_SQUARE);
  }

  /**
   * The centre of a grid square of 4, 6 or 8 characters (spec A2.4 AC7).
   *
   * @param gridSquare one that {@code GridSquareValidator} accepts
   */
  public static Point centerOf(String gridSquare) {
    String characters = gridSquare.toUpperCase(Locale.ROOT);
    double longitude = centerInDegrees(characters, 0, 360) - 180;
    double latitude = centerInDegrees(characters, 1, 180) - 90;
    return Coordinates.toPoint(latitude, longitude);
  }

  private static int subsquareIndex(double degrees, int range) {
    int index = (int) Math.floor(degrees * SUBSQUARES_AROUND_THE_EARTH / range);
    return Math.clamp(index, 0, SUBSQUARES_AROUND_THE_EARTH - 1);
  }

  private static char letter(char first, int index) {
    return (char) (first + index);
  }

  private static double centerInDegrees(String characters, int offset, double range) {
    double partSize = range;
    double degrees = 0;
    for (int step = 0; step < characters.length() / 2; step++) {
      char character = characters.charAt(2 * step + offset);
      partSize /= PARTS_PER_STEP[step];
      degrees += partSize * (character - (Character.isDigit(character) ? '0' : 'A'));
    }
    return degrees + partSize / 2;
  }
}
