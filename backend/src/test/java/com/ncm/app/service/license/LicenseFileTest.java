package com.ncm.app.service.license;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.ncm.TestLicenseFile;
import com.ncm.app.model.license.LicenseType;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LicenseFileTest {

  @TempDir private Path folder;

  @ParameterizedTest
  @CsvSource({
    "Sun Dec 27 12:05:54 EST 2026, 2026-12-27T17:05:54Z",
    "Sun Jan  3 12:05:54 EST 2027, 2027-01-03T17:05:54Z",
    "Sun Jul  4 12:05:54 EDT 2027, 2027-07-04T16:05:54Z"
  })
  void AC4_readsTheDateOfTheFile(String date, Instant expected) {
    try (LicenseFile file = open(TestLicenseFile.gmrs().date(date))) {
      assertThat(file.date()).isEqualTo(expected);
    }
  }

  @Test
  void AC5_acceptsACompleteFileAndReadsItsRows() {
    TestLicenseFile content = TestLicenseFile.amateur().amateurLicense(1, "W1TST");

    try (LicenseFile file = open(content);
        Stream<String[]> rows = file.rows(LicenseFile.LICENSES)) {
      file.requireComplete(LicenseType.AMATEUR);
      assertThat(rows.toList())
          .singleElement()
          .satisfies(fields -> assertThat(fields).hasSize(59).contains("W1TST"));
    }
  }

  @Test
  void AC5_refusesAFileThatIsNoZip() throws IOException {
    Path path = Files.writeString(folder.resolve("page.zip"), "<html>Sorry</html>");

    assertRefused("The zip file is damaged.", () -> LicenseFile.open(path));
  }

  /** The changed byte is inside a member, so only its checksum can reveal it. */
  @Test
  void AC5_refusesAZipWithAChangedByte() throws IOException {
    byte[] zip = TestLicenseFile.gmrs(200).toZip();
    zip[zip.length / 2] ^= 1;

    assertIncomplete("The zip file is damaged.", Files.write(folder.resolve("bad.zip"), zip));
  }

  @Test
  void AC5_refusesAZipThatWasCutOff() throws IOException {
    byte[] zip = TestLicenseFile.gmrs(200).toZip();
    Path path = Files.write(folder.resolve("short.zip"), Arrays.copyOf(zip, zip.length / 2));

    assertRefused("The zip file is damaged.", () -> LicenseFile.open(path));
  }

  @ParameterizedTest
  @ValueSource(ints = {2, 4})
  void AC5_refusesADifferentNumberOfLines(int lineCount) {
    TestLicenseFile content = TestLicenseFile.gmrs(3).lineCount(TestLicenseFile.HOLDERS, lineCount);

    assertIncomplete("EN.dat has 3 lines instead of " + lineCount + ".", content.saveIn(folder));
  }

  @Test
  void AC5_refusesAFileWithoutTheAmateurDetails() {
    TestLicenseFile content = TestLicenseFile.amateur().without(TestLicenseFile.AMATEUR_DETAILS);

    try (LicenseFile file = open(content)) {
      assertRefused(
          "The FCC's line counts don't include AM.dat.",
          () -> file.requireComplete(LicenseType.AMATEUR));
    }
  }

  @Test
  void AC5_refusesAFileWithoutAReadableDate() {
    try (LicenseFile file = open(TestLicenseFile.gmrs().date("yesterday"))) {
      assertRefused("The file's date can't be read.", file::date);
    }
  }

  @Test
  void AC5_refusesLineCountsThatAreTooLarge() {
    try (LicenseFile file = open(TestLicenseFile.gmrs().date("1".repeat(64 * 1024)))) {
      assertRefused("The FCC's line counts are larger than 64 KB.", file::date);
    }
  }

  @Test
  void AC5_refusesALineThatIsTooLong() {
    TestLicenseFile content =
        TestLicenseFile.gmrs().row(TestLicenseFile.HOLDERS, "x".repeat(64 * 1024 + 1));

    assertIncomplete("EN.dat has a line longer than 64 KB.", content.saveIn(folder));
  }

  /** The zip itself is small. */
  @Test
  void AC5_refusesAMemberThatIsTooLargeWhenUnpacked() throws IOException {
    assertIncomplete("EN.dat is larger than 1 GB.", saveZipWithEmptyLines(1025));
  }

  private Path saveZipWithEmptyLines(int megabytes) throws IOException {
    Path path = folder.resolve("large.zip");
    byte[] lines = new byte[1024 * 1024];
    Arrays.fill(lines, (byte) '\n');
    try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
      zip.putNextEntry(new ZipEntry(TestLicenseFile.LICENSES));
      zip.putNextEntry(new ZipEntry(TestLicenseFile.HOLDERS));
      for (int count = 0; count < megabytes; count++) {
        zip.write(lines);
      }
      zip.putNextEntry(new ZipEntry("counts"));
      long lineCount = (long) megabytes * lines.length;
      zip.write(
          "0 /x/HD.dat\n%d /x/EN.dat\n".formatted(lineCount).getBytes(StandardCharsets.UTF_8));
    }
    return path;
  }

  private LicenseFile open(TestLicenseFile content) {
    return LicenseFile.open(content.saveIn(folder));
  }

  private static void assertIncomplete(String reason, Path path) {
    try (LicenseFile file = LicenseFile.open(path)) {
      assertRefused(reason, () -> file.requireComplete(LicenseType.GMRS));
    }
  }

  private static void assertRefused(String reason, Runnable action) {
    assertThatExceptionOfType(LicenseFileRefusedException.class)
        .isThrownBy(action::run)
        .withMessage(reason);
  }
}
