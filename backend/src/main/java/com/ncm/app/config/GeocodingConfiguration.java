package com.ncm.app.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * The external services that convert locations (spec A2.4 §3.3). Without redirects, for the keys.
 */
@Configuration
class GeocodingConfiguration {

  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  @Bean
  RestClient tomTomRestClient(@Value("${ncm.tomtom.base-url}") String baseUrl) {
    return RestClients.withoutRedirects(baseUrl, TIMEOUT);
  }

  @Bean
  RestClient what3WordsRestClient(@Value("${ncm.what3words.base-url}") String baseUrl) {
    return RestClients.withoutRedirects(baseUrl, TIMEOUT);
  }
}
