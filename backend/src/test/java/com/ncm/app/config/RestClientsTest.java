package com.ncm.app.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class RestClientsTest {

  private final CountDownLatch testIsOver = new CountDownLatch(1);
  private HttpServer server;

  @BeforeEach
  void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.start();
  }

  @AfterEach
  void stopServer() {
    testIsOver.countDown();
    server.stop(0);
  }

  @Test
  void A23_AC3_aRedirectIsNotFollowed() {
    server.createContext(
        "/",
        exchange -> {
          exchange.getResponseHeaders().add("Location", "/elsewhere");
          exchange.sendResponseHeaders(302, -1);
          exchange.close();
        });

    assertThat(client().get().uri("/file").retrieve().toBodilessEntity().getStatusCode())
        .isEqualTo(HttpStatus.FOUND);
  }

  /** The FCC's server refuses Java clients that ask for one (HTTP 403, seen on 2026-12-29). */
  @Test
  void A23_AC3_noCompressedAnswerIsAskedFor() {
    AtomicReference<String> acceptedEncoding = new AtomicReference<>("no request came");
    server.createContext(
        "/",
        exchange -> {
          acceptedEncoding.set(exchange.getRequestHeaders().getFirst("Accept-Encoding"));
          exchange.sendResponseHeaders(204, -1);
          exchange.close();
        });

    client().get().uri("/file").retrieve().toBodilessEntity();

    assertThat(acceptedEncoding).hasNullValue();
  }

  /** Otherwise a download that stops halfway would keep the import running forever. */
  @Test
  void A23_AC5_anAnswerThatStopsHalfwayEndsWithTheTimeout() {
    server.createContext(
        "/",
        exchange -> {
          exchange.sendResponseHeaders(200, 1000);
          exchange.getResponseBody().write(1);
          exchange.getResponseBody().flush();
          await(testIsOver);
        });

    assertThatExceptionOfType(RestClientException.class)
        .isThrownBy(() -> client().get().uri("/file").retrieve().body(byte[].class));
  }

  private RestClient client() {
    return RestClients.withoutRedirects(
        "http://localhost:" + server.getAddress().getPort(), Duration.ofSeconds(1));
  }

  private static void await(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }
}
