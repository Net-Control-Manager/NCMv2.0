package com.ncm.app.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
class Smtp2GoConfiguration {

  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

  /** Long enough to upload the largest allowed attachments. */
  private static final Duration READ_TIMEOUT = Duration.ofSeconds(120);

  /** Never follows redirects, so the API key can't be sent to another host. */
  @Bean
  RestClient smtp2GoRestClient(@Value("${ncm.smtp2go.base-url}") String baseUrl) {
    HttpClient httpClient =
        HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
    requestFactory.setReadTimeout(READ_TIMEOUT);
    return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
  }
}
