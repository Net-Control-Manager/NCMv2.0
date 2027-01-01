package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class JpegSegmentsTest {

  private static final String APP0 = "FFE00004ABCD";
  private static final String SCAN = "FFDA0002";

  @ParameterizedTest
  @CsvSource({"1, 0", "3, 2", "6, 1", "8, 3", "2, 0", "0, 0", "9, 0"})
  void A32_AC7_readsHowAPhoneWasHeld(int orientation, int quarterTurns) {
    String bigEndian =
        "4D4D002A00000008"
            + "0002"
            + "010F000200000001"
            + "00000000"
            + "0112000300000001"
            + "%04X0000".formatted(orientation);
    String littleEndian =
        "49492A0008000000" + "0100" + "1201030001000000" + "%02X000000".formatted(orientation);

    assertThat(quarterTurns("FFD8" + APP0 + exif(bigEndian) + SCAN)).isEqualTo(quarterTurns);
    assertThat(quarterTurns("FFD8" + exif(littleEndian) + SCAN)).isEqualTo(quarterTurns);
  }

  /** Lengths and places that lead out of the file, or nowhere. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "FFD8",
        "FFD8FF",
        "FFD8FFE1",
        "FFD8FFE1FFFF457869660000",
        "FFD8FFE10000457869660000",
        "FFD8FFE10008457869660000",
        "FFD8FFE10010457869660000" + "4D4D002A7FFFFFFF",
        "FFD8FFE10010457869660000" + "4D4D002AFFFFFFFF",
        "FFD8FFE10012457869660000" + "4D4D002A00000008FFFF",
        "FFD8" + APP0 + SCAN,
      })
  void A32_AC7_aBrokenNoteIsNoNote(String jpeg) {
    assertThat(quarterTurns(jpeg)).isZero();
  }

  @Test
  void A32_AC7_countsTheScans() {
    assertThat(JpegSegments.countScans(bytes("FFD8" + SCAN + "0011" + SCAN + "FFD9"))).isEqualTo(2);
    assertThat(JpegSegments.countScans(bytes("FFD8FFFFDA"))).isEqualTo(1);
    assertThat(JpegSegments.countScans(new byte[0])).isZero();
  }

  /** A phone's small picture in front of the photo, and the second picture or video behind it. */
  @Test
  void A32_AC7_countsNoScansThatAreNeverDecoded() {
    String smallPicture = "FFE10006" + SCAN;

    assertThat(JpegSegments.countScans(bytes("FFD8" + smallPicture + SCAN + "FFD9" + SCAN)))
        .isEqualTo(1);
  }

  /** Each of these could hide the last scan from NCM, but not from the decoder. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        // An end inside a comment.
        "FFFE0004FFD9",
        // An end without its marker, and bytes that stand for FF in a picture.
        "FF00D9FF00FFD0",
        // A marker that the decoder skips, with something like a length behind it.
        "FF02FFFF",
        "FF010008",
        "FFDEFFFF",
        "FFF0FFFF",
        // A length shorter than itself.
        "FFFE0000",
      })
  void A32_AC7_noScanCanBeHidden(String between) {
    assertThat(JpegSegments.countScans(bytes("FFD8" + SCAN + between + SCAN + "00FFD9")))
        .isEqualTo(2);
  }

  private static String exif(String tiff) {
    return "FFE1%04X457869660000%s".formatted(2 + 6 + tiff.length() / 2, tiff);
  }

  private static int quarterTurns(String jpeg) {
    return JpegSegments.quarterTurns(bytes(jpeg));
  }

  private static byte[] bytes(String hex) {
    return HexFormat.of().parseHex(hex);
  }
}
