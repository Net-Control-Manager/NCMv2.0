package com.ncm.app.service.license;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Counts the lines of one member of a license file. Refuses sizes far above what the FCC sends, so
 * that a wrong file can't fill the memory or the database.
 */
@RequiredArgsConstructor
class LineCounter {

  /** 1 GB. The largest member had 241 MB in December 2026. */
  private static final long MOST_BYTES = 1L << 30;

  /** The later steps read whole lines into memory. A normal one has a few hundred bytes. */
  private static final int MOST_BYTES_PER_LINE = 64 * 1024;

  private final String member;

  @Getter private long lines;
  private long bytes;
  private int bytesInLine;

  void add(byte[] content, int length) {
    bytes += length;
    if (bytes > MOST_BYTES) {
      throw new LicenseFileRefusedException(member + " is larger than 1 GB.");
    }
    for (int index = 0; index < length; index++) {
      add(content[index]);
    }
  }

  private void add(byte character) {
    if (character == '\n') {
      lines++;
      bytesInLine = 0;
      return;
    }
    bytesInLine++;
    if (bytesInLine > MOST_BYTES_PER_LINE) {
      throw new LicenseFileRefusedException(member + " has a line longer than 64 KB.");
    }
  }
}
