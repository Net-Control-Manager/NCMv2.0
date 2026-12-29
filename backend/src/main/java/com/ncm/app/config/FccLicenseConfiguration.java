package com.ncm.app.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class FccLicenseConfiguration {

  /** Long enough for the larger file (about 200 MB) over a slow connection. */
  private static final Duration DOWNLOAD_TIMEOUT = Duration.ofHours(1);

  @Bean
  RestClient fccLicenseRestClient(@Value("${ncm.fcc-licenses.base-url}") String baseUrl) {
    return RestClients.withoutRedirects(baseUrl, DOWNLOAD_TIMEOUT);
  }
}
