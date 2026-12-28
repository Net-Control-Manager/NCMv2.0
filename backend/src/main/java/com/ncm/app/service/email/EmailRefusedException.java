package com.ncm.app.service.email;

import lombok.Getter;

/**
 * SMTP2Go didn't accept an email. The reason can quote SMTP2Go, so it belongs in the email log
 * only: it is kept out of the exception message, and this exception never leaves the package.
 */
@Getter
class EmailRefusedException extends RuntimeException {

  private final String reason;

  EmailRefusedException(String reason) {
    super("SMTP2Go didn't accept the email");
    this.reason = reason;
  }
}
