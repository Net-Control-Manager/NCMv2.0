package com.ncm.app.util;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.locationtech.jts.geom.Point;

/** Reads coordinates that someone typed (spec A2.4 AC9). */
public final class CoordinateTexts {

  private static final String BETWEEN = "(?:\\s*[,;/]\\s*|\\s+)";

  /** Two numbers, such as "39.0997, -94.5786". */
  private static final Pattern DECIMAL =
      Pattern.compile("([+-]?\\d{1,3}(?:\\.\\d+)?)°?" + BETWEEN + "([+-]?\\d{1,3}(?:\\.\\d+)?)°?");

  /** Degrees, and optionally minutes and seconds, each with or without its sign. */
  private static final String ANGLE =
      "(\\d{1,3}(?:\\.\\d+)?)(?:(?:\\s*°\\s*|\\s+)([0-5]?\\d(?:\\.\\d+)?)"
          + "(?:(?:\\s*['′’]\\s*|\\s+)([0-5]?\\d(?:\\.\\d+)?))?)?\\s*(?:[°'′’\"″”]|'')?";

  /** Such as 39°5'59"N 94°34'43"W. */
  private static final Pattern DIRECTION_LAST =
      Pattern.compile(
          ANGLE + "\\s*([NS])" + BETWEEN + "?" + ANGLE + "\\s*([EW])", Pattern.CASE_INSENSITIVE);

  /** Such as N39 5.98 W94 34.72. */
  private static final Pattern DIRECTION_FIRST =
      Pattern.compile(
          "([NS])\\s*" + ANGLE + BETWEEN + "?([EW])\\s*" + ANGLE, Pattern.CASE_INSENSITIVE);

  private CoordinateTexts() {}

  /**
   * The latitude comes first. Empty if the text isn't coordinates from start to end. The point can
   * be out of range: check it with {@link Coordinates#areInRange}.
   */
  public static Optional<Point> parse(String text) {
    Matcher decimal = DECIMAL.matcher(text);
    if (decimal.matches()) {
      return Optional.of(
          Coordinates.toPoint(
              Double.parseDouble(decimal.group(1)), Double.parseDouble(decimal.group(2))));
    }
    Matcher last = DIRECTION_LAST.matcher(text);
    if (last.matches()) {
      return Optional.of(
          Coordinates.toPoint(
              toDegrees(last, 1, last.group(4)), toDegrees(last, 5, last.group(8))));
    }
    Matcher first = DIRECTION_FIRST.matcher(text);
    if (first.matches()) {
      return Optional.of(
          Coordinates.toPoint(
              toDegrees(first, 2, first.group(1)), toDegrees(first, 6, first.group(5))));
    }
    return Optional.empty();
  }

  /**
   * @param group the group with the degrees; minutes and seconds follow it
   */
  private static double toDegrees(Matcher angle, int group, String direction) {
    double degrees =
        toNumber(angle.group(group))
            + toNumber(angle.group(group + 1)) / 60
            + toNumber(angle.group(group + 2)) / 3600;
    return "SW".contains(direction.toUpperCase(Locale.ROOT)) ? -degrees : degrees;
  }

  private static double toNumber(String digits) {
    return digits == null ? 0 : Double.parseDouble(digits);
  }
}
