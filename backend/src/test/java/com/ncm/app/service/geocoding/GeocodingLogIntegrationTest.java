package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.app.dto.location.CrossStreets;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import com.ncm.app.service.systemstatus.SystemLogWriter;
import com.ncm.app.util.Coordinates;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** With every logger on its most detailed level, also those of Spring and the JDK. */
@ExtendWith(OutputCaptureExtension.class)
class GeocodingLogIntegrationTest extends IntegrationTest {

  /** Logs the requests that it receives. It belongs to the test, not to the app. */
  private static final String STAND_IN_LOGGER = "com.sun.net.httpserver";

  private static final List<String> PRIVATE =
      List.of(
          TestGeocoding.KEY,
          "Green",
          "Summit",
          "Jackson",
          "Douglas",
          "Tudor",
          "filled.count",
          "38.9142",
          "94.3781",
          "EM28");

  private final GeocodingService service;
  private final TestGeocoding testGeocoding;
  private final LoggingSystem loggingSystem;
  private final SystemErrorRecorder systemErrorRecorder;
  private final SystemLogWriter systemLogWriter;

  @Autowired
  GeocodingLogIntegrationTest(
      GeocodingService service,
      TestGeocoding testGeocoding,
      LoggingSystem loggingSystem,
      SystemErrorRecorder systemErrorRecorder,
      SystemLogWriter systemLogWriter) {
    this.service = service;
    this.testGeocoding = testGeocoding;
    this.loggingSystem = loggingSystem;
    this.systemErrorRecorder = systemErrorRecorder;
    this.systemLogWriter = systemLogWriter;
  }

  @BeforeEach
  void logEverything() throws Exception {
    testGeocoding.setKeys();
    storeWhatEarlierTestsLeft();
    loggingSystem.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.TRACE);
    loggingSystem.setLogLevel(STAND_IN_LOGGER, LogLevel.OFF);
  }

  @AfterEach
  void reset() {
    loggingSystem.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.INFO);
    loggingSystem.setLogLevel(STAND_IN_LOGGER, null);
    testGeocoding.reset();
  }

  @Test
  void AC12_whatIsFoundIsNotLogged(CapturedOutput log) {
    testGeocoding.everythingIsFound();

    convertEveryForm();

    assertThat(log.getAll())
        .contains("DefaultRestClient")
        .doesNotContain("Geocoding failed")
        .doesNotContain(PRIVATE);
  }

  @Test
  void AC12_eachFailureIsLoggedWithItsKindAndHttpStatusOnly(CapturedOutput log) {
    String quote = "{\"error\": \"%s\"}".formatted(String.join(" ", PRIVATE));
    GeocodingStandIn.reply("/search", 403, quote);
    GeocodingStandIn.reply("/convert", 402, quote);

    convertEveryForm();

    assertThat(log.getAll())
        .contains("Geocoding failed: STREET_ADDRESS is SERVICE_UNAVAILABLE (HTTP 403)")
        .contains("Geocoding failed: CROSS_STREET is SERVICE_UNAVAILABLE (HTTP 403)")
        .contains("Geocoding failed: WHAT3WORDS is SERVICE_UNAVAILABLE (HTTP 402)")
        .doesNotContain(PRIVATE);
  }

  @Test
  void AC12_aMissingKeyIsLoggedToo(CapturedOutput log) {
    testGeocoding.removeKeys();

    convertEveryForm();

    assertThat(log.getAll())
        .contains("Geocoding failed: WHAT3WORDS is KEY_MISSING (no request)")
        .doesNotContain(PRIVATE);
  }

  /**
   * Log lines and errors of earlier tests wait in memory until a job stores them. On the most
   * detailed level, the database driver would print them into this test's log.
   */
  private void storeWhatEarlierTestsLeft() {
    systemErrorRecorder.storeWaitingErrors();
    systemLogWriter.storeWaitingLines();
  }

  private void convertEveryForm() {
    service.convertAddress("220 SE Green St, Lee's Summit");
    service.convertCrossStreets(
        "Douglas\\Tudor", new CrossStreets(List.of("Douglas", "Tudor"), "Lee's Summit"));
    service.convertCoordinates("38.9142, -94.3781", Coordinates.toPoint(38.9142, -94.3781));
    service.convertWhat3Words("filled.count.soap");
    service.convertGridSquare("EM28TV");
  }
}
