package com.ncm.app.config.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;

/** The real leak check, against a server that answers like Have I Been Pwned. */
@ExtendWith(OutputCaptureExtension.class)
class PasswordConfigurationTest {

  /** SHA-1 of "password", split the way the service expects it. */
  private static final String HASH_START = "5BAA6";

  private static final String HASH_REST = "1E4C9B93F3F0682250B6CF8331B7EE68FD8";

  private HttpServer server;
  private CompromisedPasswordChecker checker;
  private volatile String requestedPath;

  @BeforeEach
  void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.start();
    String baseUrl = "http://localhost:%d/range/".formatted(server.getAddress().getPort());
    checker = new PasswordConfiguration().leakedPasswordChecker(baseUrl);
  }

  @AfterEach
  void stopServer() {
    server.stop(0);
  }

  @Test
  void AC2_findsALeakedPasswordFromTheStartOfItsHash() {
    answer(200, HASH_REST + ":42");

    assertThat(checker.check("password").isCompromised()).isTrue();
    assertThat(requestedPath).isEqualTo("/range/" + HASH_START);
  }

  @Test
  void AC2_acceptsAPasswordThatIsNotInTheAnswer() {
    answer(200, "0000000000000000000000000000000000A:1");

    assertThat(checker.check("password").isCompromised()).isFalse();
  }

  @Test
  void AC2_acceptsThePasswordIfTheServiceAnswersWithAnError(CapturedOutput output) {
    answer(503, "down");

    assertThat(checker.check("password").isCompromised()).isFalse();
    assertThat(output).contains("Leaked password check failed: HTTP 503");
  }

  @Test
  void AC2_acceptsThePasswordIfTheServiceCannotBeReached(CapturedOutput output) {
    server.stop(0);

    assertThat(checker.check("password").isCompromised()).isFalse();
    assertThat(output).contains("Leaked password check failed: java.net.ConnectException");
  }

  @Test
  void AC2_acceptsThePasswordIfTheServiceDoesNotAnswerInTime(CapturedOutput output) {
    server.createContext("/", exchange -> {}); // never answers

    assertThat(checker.check("password").isCompromised()).isFalse();
    assertThat(output).contains("Leaked password check failed: ");
  }

  private void answer(int status, String text) {
    byte[] body = text.getBytes(StandardCharsets.UTF_8);
    server.createContext(
        "/",
        exchange -> {
          requestedPath = exchange.getRequestURI().getPath();
          exchange.sendResponseHeaders(status, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
  }
}
