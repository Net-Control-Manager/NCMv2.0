package com.ncm.app.service.license;

import com.ncm.app.model.license.LicenseType;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Turns rows of the FCC's file into rows for {@code StagingTable}. Positions count from 1, as in
 * the FCC's own description of its files.
 */
final class LicenseRows {

  private static final int FCC_ID = 2;
  private static final int CALLSIGN = 5;
  private static final int STATUS = 6;
  private static final int SERVICE_CODE = 7;
  private static final int GRANT_DATE = 8;
  private static final int EXPIRY_DATE = 9;

  /**
   * Entity name, first name, middle initial, last name, suffix, street, city, state, ZIP, PO box,
   * attention line, FRN.
   */
  private static final int[] HOLDER = {8, 9, 10, 11, 12, 16, 17, 18, 19, 20, 21, 23};

  private static final int HOLDER_FIELDS = 30;

  /** Operator class, the trustee's callsign and name, previous callsign. */
  private static final int[] AMATEUR_DETAILS = {6, 9, 18, 16};

  private static final int AMATEUR_DETAILS_FIELDS = 18;

  private static final Pattern FCC_ID_FORMAT = Pattern.compile("[0-9]{1,18}");
  private static final Pattern CONTROL_CHARACTERS = Pattern.compile("\\p{Cntrl}+");
  private static final String ACTIVE = "A";
  private static final DateTimeFormatter FCC_DATE =
      DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(ResolverStyle.STRICT);

  /** Java puts this character where the file's bytes aren't text. */
  private static final String UNREADABLE = "\uFFFD";

  private LicenseRows() {}

  static boolean isActive(String[] fields) {
    return fields.length >= STATUS && ACTIVE.equals(text(fields, STATUS));
  }

  /**
   * Empty if the license can't be used (AC7). Extra fields don't matter: in the FCC's files they
   * come after the ones that are used.
   */
  static Optional<List<String>> toLicense(LicenseType type, String[] fields) {
    if (fields.length < EXPIRY_DATE
        || !hasFccId(fields)
        || !type.allowsCallsign(text(fields, CALLSIGN))
        || text(fields, SERVICE_CODE) == null) {
      return Optional.empty();
    }
    try {
      return Optional.of(
          Arrays.asList(
              text(fields, FCC_ID),
              text(fields, CALLSIGN),
              text(fields, SERVICE_CODE),
              isoDate(text(fields, GRANT_DATE)),
              isoDate(text(fields, EXPIRY_DATE))));
    } catch (DateTimeException exception) {
      return Optional.empty();
    }
  }

  /**
   * For an Active license that can't be used: its ID, and its callsign if that is valid. Empty if
   * the license can be used, or if its ID can't be read.
   */
  static Optional<List<String>> toUnreadableLicense(LicenseType type, String[] fields) {
    if (!hasFccId(fields) || toLicense(type, fields).isPresent()) {
      return Optional.empty();
    }
    String callsign = text(fields, CALLSIGN);
    return Optional.of(
        Arrays.asList(text(fields, FCC_ID), type.allowsCallsign(callsign) ? callsign : null));
  }

  /** Empty if it isn't known whose row it is. Marked as damaged if the rest can't be read (AC7). */
  static Optional<List<String>> toHolder(String[] fields) {
    return toDetails(fields, HOLDER_FIELDS, HOLDER);
  }

  /** Like {@link #toHolder}. */
  static Optional<List<String>> toAmateurDetails(String[] fields) {
    return toDetails(fields, AMATEUR_DETAILS_FIELDS, AMATEUR_DETAILS);
  }

  private static Optional<List<String>> toDetails(
      String[] fields, int expectedFields, int[] positions) {
    if (!hasFccId(fields)) {
      return Optional.empty();
    }
    boolean isDamaged = !isReadable(fields, expectedFields);
    List<String> row = new ArrayList<>(List.of(text(fields, FCC_ID), String.valueOf(isDamaged)));
    for (int position : positions) {
      row.add(isDamaged ? null : text(fields, position));
    }
    return Optional.of(row);
  }

  /** With an extra field, nobody can tell which of the others moved. */
  private static boolean isReadable(String[] fields, int expectedFields) {
    return fields.length == expectedFields
        && Arrays.stream(fields).noneMatch(field -> field.contains(UNREADABLE));
  }

  private static boolean hasFccId(String[] fields) {
    return fields.length >= FCC_ID && FCC_ID_FORMAT.matcher(fields[FCC_ID - 1]).matches();
  }

  private static String isoDate(String date) {
    return date == null ? null : LocalDate.parse(date, FCC_DATE).toString();
  }

  /** Null if the field is empty. A few addresses contain tabs, which become spaces. */
  private static String text(String[] fields, int position) {
    String text = CONTROL_CHARACTERS.matcher(fields[position - 1]).replaceAll(" ").strip();
    return text.isEmpty() ? null : text;
  }
}
