package com.ncm.app.service.license;

/**
 * The result of an import, for the log.
 *
 * @param damaged imported, but without a holder or amateur details that can be read
 */
record ImportedLicenses(long imported, long skipped, long damaged) {}
