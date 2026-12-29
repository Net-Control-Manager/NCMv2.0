package com.ncm.app.service.license;

import com.ncm.app.model.license.LicenseType;
import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.CheckedInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * One weekly file of the FCC: a zip with a member per kind of row, and the member {@code counts}
 * with the file's date and the number of lines of every other member (spec A2.3 §5).
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
class LicenseFile implements AutoCloseable {

  static final String LICENSES = "HD.dat";
  static final String HOLDERS = "EN.dat";
  static final String AMATEUR_DETAILS = "AM.dat";

  private static final String COUNTS = "counts";

  /** For example "Sun Dec 27 12:05:54 EST 2026". A day below 10 has an extra space before it. */
  private static final DateTimeFormatter FILE_DATE =
      DateTimeFormatter.ofPattern("'File Creation Date: 'EEE MMM ppd HH:mm:ss zzz uuuu", Locale.US);

  /** For example "647328 /some/folder/HD.dat". */
  private static final Pattern LINE_COUNT = Pattern.compile("\\s*(\\d{1,18}) (?:.*/)?(\\w+\\.dat)");

  private static final int BUFFER_SIZE = 64 * 1024;

  /** The FCC's has less than 1 KB. */
  private static final int MOST_COUNTS_BYTES = 64 * 1024;

  private final ZipFile zip;

  static LicenseFile open(Path path) {
    try {
      return new LicenseFile(new ZipFile(path.toFile()));
    } catch (IOException exception) {
      throw damaged();
    }
  }

  /** When the FCC made the file. */
  Instant date() {
    try {
      return ZonedDateTime.parse(counts().getFirst(), FILE_DATE).toInstant();
    } catch (DateTimeException | NoSuchElementException exception) {
      throw new LicenseFileRefusedException("The file's date can't be read.");
    }
  }

  /**
   * AC5: refuses a damaged zip, a missing member, and a member with missing or extra lines. Also
   * one that is too large. Call it before {@link #rows}, which relies on that.
   */
  void requireComplete(LicenseType type) {
    Map<String, Long> lineCounts = lineCounts();
    neededMembers(type)
        .filter(member -> !lineCounts.containsKey(member))
        .findFirst()
        .ifPresent(member -> {
          throw new LicenseFileRefusedException(
              "The FCC's line counts don't include " + member + ".");
        });
    lineCounts.forEach(this::requireUndamaged);
  }

  /** The rows of a member, split into their fields. Close the stream. */
  Stream<String[]> rows(String member) {
    InputStream content = open(member);
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(content, StandardCharsets.UTF_8));
    return reader.lines().map(line -> line.split("\\|", -1)).onClose(() -> closeFile(reader));
  }

  @Override
  public void close() {
    closeFile(zip);
  }

  private Map<String, Long> lineCounts() {
    return counts().stream()
        .map(LINE_COUNT::matcher)
        .filter(Matcher::matches)
        .collect(Collectors.toMap(line -> line.group(2), line -> Long.valueOf(line.group(1))));
  }

  private void requireUndamaged(String member, long expectedLines) {
    CRC32 checksum = new CRC32();
    long lines;
    try (InputStream content = new CheckedInputStream(open(member), checksum)) {
      lines = countLines(member, content);
    } catch (IOException exception) {
      throw damaged();
    }
    if (checksum.getValue() != zip.getEntry(member).getCrc()) {
      throw damaged();
    }
    if (lines != expectedLines) {
      throw new LicenseFileRefusedException(
          "%s has %d lines instead of %d.".formatted(member, lines, expectedLines));
    }
  }

  private static long countLines(String member, InputStream content) throws IOException {
    byte[] buffer = new byte[BUFFER_SIZE];
    LineCounter counter = new LineCounter(member);
    for (int length = content.read(buffer); length >= 0; length = content.read(buffer)) {
      counter.add(buffer, length);
    }
    return counter.getLines();
  }

  private static Stream<String> neededMembers(LicenseType type) {
    return type == LicenseType.AMATEUR
        ? Stream.of(LICENSES, HOLDERS, AMATEUR_DETAILS)
        : Stream.of(LICENSES, HOLDERS);
  }

  private List<String> counts() {
    try (InputStream content = open(COUNTS)) {
      byte[] counts = content.readNBytes(MOST_COUNTS_BYTES + 1);
      if (counts.length > MOST_COUNTS_BYTES) {
        throw new LicenseFileRefusedException("The FCC's line counts are larger than 64 KB.");
      }
      return new String(counts, StandardCharsets.UTF_8).lines().toList();
    } catch (IOException exception) {
      throw damaged();
    }
  }

  private InputStream open(String member) {
    ZipEntry entry = zip.getEntry(member);
    if (entry == null) {
      throw new LicenseFileRefusedException("The file has no " + member + ".");
    }
    try {
      return zip.getInputStream(entry);
    } catch (IOException exception) {
      throw damaged();
    }
  }

  private static void closeFile(Closeable file) {
    try {
      file.close();
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private static LicenseFileRefusedException damaged() {
    return new LicenseFileRefusedException("The zip file is damaged.");
  }
}
