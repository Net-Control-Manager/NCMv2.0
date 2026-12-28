package com.ncm.app.config.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The login of the first Admin (spec A2.2 AC1). Both values may be missing once an Admin exists, so
 * they are checked when they are needed and not when the app reads them.
 */
@ConfigurationProperties("ncm.first-admin")
public record FirstAdminSettings(String email, String password) {

  private static final String PLACEHOLDER_START = "change-me";

  /** Refuses missing values and the placeholders in .env.example. */
  public void requireRealValues() {
    if (isMissing(email) || !email.contains("@")) {
      throw new IllegalStateException(
          "There is no Admin yet: set NCM_FIRST_ADMIN_EMAIL to the first Admin's email address");
    }
    if (isMissing(password)) {
      throw new IllegalStateException(
          "There is no Admin yet: set NCM_FIRST_ADMIN_PASSWORD to a password of your own");
    }
  }

  private static boolean isMissing(String value) {
    return value == null || value.isBlank() || value.startsWith(PLACEHOLDER_START);
  }

  /** Masked, so the login never reaches a log. */
  @Override
  public String toString() {
    return "FirstAdminSettings[****]";
  }
}
