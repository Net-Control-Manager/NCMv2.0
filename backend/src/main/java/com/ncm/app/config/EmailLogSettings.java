package com.ncm.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * How long the email log is kept.
 *
 * @param retentionDays 0 keeps every log forever
 */
@ConfigurationProperties("ncm.email-log")
public record EmailLogSettings(int retentionDays) {

  public EmailLogSettings {
    if (retentionDays < 0) {
      throw new IllegalArgumentException("ncm.email-log.retention-days can't be negative");
    }
  }

  public boolean isKeptForever() {
    return retentionDays == 0;
  }
}
