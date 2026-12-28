package com.ncm.app.dto.email;

/** The subject and content of an email. An email needs an HTML body, a plain-text body, or both. */
public record EmailBody(String subject, String htmlBody, String textBody) {

  /** Masked, because a rendered email can hold a 2FA code or a reset link as plain text. */
  @Override
  public String toString() {
    return "EmailBody[****]";
  }
}
