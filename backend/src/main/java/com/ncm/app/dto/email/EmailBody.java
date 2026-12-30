package com.ncm.app.dto.email;

import io.swagger.v3.oas.annotations.media.Schema;

/** The subject and content of an email. An email needs an HTML body, a plain-text body, or both. */
public record EmailBody(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String subject,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String htmlBody,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String textBody) {

  /** Masked, because a rendered email can hold a 2FA code or a reset link as plain text. */
  @Override
  public String toString() {
    return "EmailBody[****]";
  }
}
