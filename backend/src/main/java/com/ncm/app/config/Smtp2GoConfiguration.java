package com.ncm.app.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class Smtp2GoConfiguration {

  /** Long enough to upload the largest allowed attachments. */
  private static final Duration READ_TIMEOUT = Duration.ofSeconds(120);

  /** Without redirects, so the API key can't be sent to another host. */
  @Bean
  RestClient smtp2GoRestClient(@Value("${ncm.smtp2go.base-url}") String baseUrl) {
    return RestClients.withoutRedirects(baseUrl, READ_TIMEOUT);
  }
}
