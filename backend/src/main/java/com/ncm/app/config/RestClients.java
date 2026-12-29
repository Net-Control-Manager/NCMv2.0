package com.ncm.app.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Makes the clients for external services. */
final class RestClients {

  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

  private RestClients() {}

  /**
   * Never follows redirects, so nothing can be sent to, or come from, another host.
   *
   * @param timeout for the whole answer, not only for its start
   */
  static RestClient withoutRedirects(String baseUrl, Duration timeout) {
    HttpClient httpClient =
        HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
    requestFactory.setReadTimeout(timeout);
    // The FCC's server answers 403 to Java clients that ask for a compressed answer.
    requestFactory.enableCompression(false);
    return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
  }
}
