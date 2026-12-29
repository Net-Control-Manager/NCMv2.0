package com.ncm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Builds small zips like the FCC's weekly files, right or wrong in every way a test needs. */
public class TestLicenseFile {

  public static final String LICENSES = "HD.dat";
  public static final String HOLDERS = "EN.dat";
  public static final String AMATEUR_DETAILS = "AM.dat";

  private static final int FIRST_FCC_ID = 1000;

  private final Map<String, List<String>> members = new LinkedHashMap<>();
  private final Map<String, Integer> wrongLineCounts = new LinkedHashMap<>();
  private String date = "Sun Dec 27 12:05:54 EST 2026";

  private TestLicenseFile(List<String> names) {
    names.forEach(name -> members.put(name, new ArrayList<>()));
  }

  public static TestLicenseFile amateur() {
    return new TestLicenseFile(List.of(LICENSES, HOLDERS, AMATEUR_DETAILS));
  }

  public static TestLicenseFile gmrs() {
    return new TestLicenseFile(List.of(LICENSES, HOLDERS));
  }

  /** A GMRS file with this many good licenses, from WRAA000 with the ID 1000 on. */
  public static TestLicenseFile gmrs(int licenses) {
    TestLicenseFile file = gmrs();
    for (int number = 0; number < licenses; number++) {
      file.gmrsLicense(FIRST_FCC_ID + number, gmrsCallsign(number));
    }
    return file;
  }

  public static String gmrsCallsign(int number) {
    return "WRA%c%03d".formatted('A' + number / 1000, number % 1000);
  }

  public TestLicenseFile date(String fileDate) {
    date = fileDate;
    return this;
  }

  public TestLicenseFile gmrsLicense(long fccId, String callsign) {
    return row(LICENSES, licenseRow(fccId, callsign, "A", "ZA"))
        .row(HOLDERS, holderRow(fccId, callsign));
  }

  public TestLicenseFile amateurLicense(long fccId, String callsign) {
    return row(LICENSES, licenseRow(fccId, callsign, "A", "HA"))
        .row(HOLDERS, holderRow(fccId, callsign))
        .row(AMATEUR_DETAILS, amateurDetailsRow(fccId, callsign));
  }

  public TestLicenseFile row(String member, String row) {
    members.get(member).add(row);
    return this;
  }

  public TestLicenseFile without(String member) {
    members.remove(member);
    return this;
  }

  public TestLicenseFile lineCount(String member, int lines) {
    wrongLineCounts.put(member, lines);
    return this;
  }

  public static String licenseRow(long fccId, String callsign, String status, String service) {
    return row(
        59,
        Map.of(
            1,
            "HD",
            2,
            "" + fccId,
            5,
            callsign,
            6,
            status,
            7,
            service,
            8,
            "03/09/2020",
            9,
            "03/10/2030"));
  }

  public static String holderRow(long fccId, String callsign) {
    return row(30, holderFields(fccId, callsign));
  }

  public static Map<Integer, String> holderFields(long fccId, String callsign) {
    Map<Integer, String> fields = new LinkedHashMap<>();
    fields.put(1, "EN");
    fields.put(2, "" + fccId);
    fields.put(5, callsign);
    fields.put(8, "Example, Robin Q");
    fields.put(9, "Robin");
    fields.put(10, "Q");
    fields.put(11, "Example");
    fields.put(12, "Jr");
    fields.put(16, "1 Test \"Road\"");
    fields.put(17, "Testville");
    fields.put(18, "mo");
    fields.put(19, "640630001");
    fields.put(20, "12");
    fields.put(21, "Front desk");
    fields.put(23, "0001234567");
    return fields;
  }

  public static String amateurDetailsRow(long fccId, String callsign) {
    return row(
        18,
        Map.of(
            1,
            "AM",
            2,
            "" + fccId,
            5,
            callsign,
            6,
            "E",
            9,
            "K1TST",
            16,
            "KA1TST",
            18,
            "Example, Alex"));
  }

  /** Positions count from 1. */
  public static String row(int fieldCount, Map<Integer, String> fields) {
    List<String> values = new ArrayList<>();
    for (int position = 1; position <= fieldCount; position++) {
      values.add(fields.getOrDefault(position, ""));
    }
    return String.join("|", values);
  }

  public Path saveIn(Path folder) {
    try {
      return Files.write(Files.createTempFile(folder, "licenses", ".zip"), toZip());
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  public byte[] toZip() {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      // Then a test can change a byte without making the zip impossible to unpack.
      zip.setLevel(Deflater.NO_COMPRESSION);
      addMember(zip, "counts", counts());
      for (Map.Entry<String, List<String>> member : members.entrySet()) {
        addMember(zip, member.getKey(), member.getValue());
      }
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
    return bytes.toByteArray();
  }

  private List<String> counts() {
    List<String> lines = new ArrayList<>(List.of("File Creation Date: " + date));
    int total = 0;
    for (Map.Entry<String, List<String>> member : members.entrySet()) {
      int count = wrongLineCounts.getOrDefault(member.getKey(), member.getValue().size());
      lines.add("%9d /some/folder/%s".formatted(count, member.getKey()));
      total += count;
    }
    lines.add("%9d total".formatted(total));
    return lines;
  }

  private static void addMember(ZipOutputStream zip, String name, List<String> lines)
      throws IOException {
    zip.putNextEntry(new ZipEntry(name));
    for (String line : lines) {
      zip.write((line + "\r\n").getBytes(StandardCharsets.UTF_8));
    }
    zip.closeEntry();
  }
}
