package com.ncm.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where NCM is served. Links in emails are built from this and never from a request, whose {@code
 * Host} header the caller chooses.
 */
@ConfigurationProperties("ncm.site")
public record SiteSettings(String domain) {

  private static final String DOMAIN = "[A-Za-z0-9.-]+";

  public SiteSettings {
    if (domain == null || !domain.matches(DOMAIN)) {
      throw new IllegalArgumentException(
          "NCM_DOMAIN must be a domain only, such as ncm.example.com");
    }
  }

  /** The full address of a page. NCM is only served over HTTPS. */
  public String addressOf(String page) {
    return "https://" + domain + page;
  }
}
