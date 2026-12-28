package com.ncm.app.config.security;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;
import org.springframework.web.client.RestClient;

/** How passwords are hashed and checked against known leaks (spec A2.1 AC1, AC2). */
@Slf4j
@Configuration
class PasswordConfiguration {

  /** Short, because someone is waiting and the password is accepted if there is no answer. */
  private static final Duration LEAK_CHECK_TIMEOUT = Duration.ofSeconds(3);

  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  /**
   * Sends only the first 5 characters of the password's SHA-1 hash. Accepts the password if the
   * service can't be reached.
   */
  @Bean
  CompromisedPasswordChecker leakedPasswordChecker(
      @Value("${ncm.leaked-passwords.base-url}") String baseUrl) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(LEAK_CHECK_TIMEOUT).build();
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
    requestFactory.setReadTimeout(LEAK_CHECK_TIMEOUT);
    HaveIBeenPwnedRestApiPasswordChecker checker = new HaveIBeenPwnedRestApiPasswordChecker();
    checker.setRestClient(
        RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(requestFactory)
            .requestInterceptor(PasswordConfiguration::logFailedLeakCheck)
            .build());
    return checker;
  }

  /** Replaces Spring's own log line, which quotes the start of the hash (application.yml). */
  private static ClientHttpResponse logFailedLeakCheck(
      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
    try {
      ClientHttpResponse response = execution.execute(request, body);
      if (response.getStatusCode().isError()) {
        log.warn("Leaked password check failed: HTTP {}", response.getStatusCode().value());
      }
      return response;
    } catch (IOException exception) {
      log.warn("Leaked password check failed: {}", exception.getClass().getName());
      throw exception;
    }
  }
}
