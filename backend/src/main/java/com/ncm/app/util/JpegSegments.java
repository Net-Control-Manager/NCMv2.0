package com.ncm.app.util;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.HexFormat;

/** Reads what Java's own JPEG reader doesn't tell. Made for files that may be hostile. */
public final class JpegSegments {

  private static final byte[] EXIF = HexFormat.of().parseHex("457869660000");
  private static final int MARKER = 0xFF;
  private static final int START_OF_SCAN = 0xDA;
  private static final int APP1 = 0xE1;
  private static final int ORIENTATION_TAG = 0x0112;
  private static final int TAG_BYTES = 12;

  private JpegSegments() {}

  /**
   * At least how many times the file goes over the whole picture. A photo needs about ten of these
   * scans. Thousands fit into a small file, and each one costs time.
   */
  public static int countScans(byte[] jpeg) {
    int scans = 0;
    for (int i = 1; i < jpeg.length; i++) {
      if (toInt(jpeg[i - 1]) == MARKER && toInt(jpeg[i]) == START_OF_SCAN) {
        scans++;
      }
    }
    return scans;
  }

  /**
   * How many quarter turns to the right the picture needs to stand upright. Phones store photos as
   * the sensor saw them and note this beside them. 0 if there is no note, or none that makes sense.
   */
  public static int quarterTurns(byte[] jpeg) {
    try {
      return switch (findOrientation(ByteBuffer.wrap(jpeg))) {
        case 3 -> 2;
        case 6 -> 1;
        case 8 -> 3;
        default -> 0;
      };
    } catch (BufferUnderflowException | IllegalArgumentException | IndexOutOfBoundsException e) {
      return 0;
    }
  }

  /** Goes through the segments before the picture. Each says how long it is. */
  private static int findOrientation(ByteBuffer jpeg) {
    jpeg.position(2);
    while (toInt(jpeg.get()) == MARKER) {
      int kind = toInt(jpeg.get());
      int start = jpeg.position() + 2;
      int length = Short.toUnsignedInt(jpeg.getShort()) - 2;
      if (kind == START_OF_SCAN) {
        return 0;
      }
      if (kind == APP1 && isExif(jpeg, start)) {
        return readOrientation(
            jpeg.slice(start + EXIF.length, length - EXIF.length).order(ByteOrder.BIG_ENDIAN));
      }
      jpeg.position(start + length);
    }
    return 0;
  }

  private static boolean isExif(ByteBuffer jpeg, int start) {
    byte[] name = new byte[EXIF.length];
    jpeg.get(start, name);
    return Arrays.equals(name, EXIF);
  }

  /** The note is one of the tags in the first list of a TIFF file, which starts with its order. */
  private static int readOrientation(ByteBuffer tiff) {
    if (tiff.get(0) == 'I') {
      tiff.order(ByteOrder.LITTLE_ENDIAN);
    }
    int list = tiff.getInt(4);
    int tags = Short.toUnsignedInt(tiff.getShort(list));
    for (int i = 0; i < tags; i++) {
      int tag = list + 2 + i * TAG_BYTES;
      if (Short.toUnsignedInt(tiff.getShort(tag)) == ORIENTATION_TAG) {
        return tiff.getShort(tag + 8);
      }
    }
    return 0;
  }

  private static int toInt(byte value) {
    return Byte.toUnsignedInt(value);
  }
}
