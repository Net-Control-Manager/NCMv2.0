package com.ncm.app.service.license;

/**
 * An import was refused, and the current licenses stay. The reason goes into the log and into
 * emails to Admins, so it never quotes a row of the file (spec A2.3 AC14).
 */
class LicenseFileRefusedException extends RuntimeException {

  LicenseFileRefusedException(String reason) {
    super(reason);
  }
}
