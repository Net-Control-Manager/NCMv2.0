package com.ncm.app.service.license;

/**
 * How many licenses with status Active a file has.
 *
 * @param usable the ones without a mistake in the callsign or another needed field
 */
record ActiveRows(long total, long usable) {

  long skipped() {
    return total - usable;
  }
}
