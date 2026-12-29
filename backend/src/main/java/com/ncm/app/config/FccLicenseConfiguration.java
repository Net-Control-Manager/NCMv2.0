package com.ncm.app.config;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(FccLicenseSettings.class)
class FccLicenseConfiguration {

  /** Long enough for the larger file (about 200 MB) over a slow connection. */
  private static final Duration DOWNLOAD_TIMEOUT = Duration.ofHours(1);

  @Bean
  RestClient fccLicenseRestClient(FccLicenseSettings settings) {
    return RestClients.withoutRedirects(settings.baseUrl(), DOWNLOAD_TIMEOUT);
  }
}
