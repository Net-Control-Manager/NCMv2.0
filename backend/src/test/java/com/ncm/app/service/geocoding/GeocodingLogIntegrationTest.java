package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.app.dto.SecretValue;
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

  private static final SecretValue KEY = new SecretValue("made-up-key");
  private static final String SEARCH = "/search/2/geocode/";
  private static final String REVERSE = "/search/2/reverseGeocode/";
  private static final List<String> PRIVATE =
      List.of("made-up-key", "Green", "Summit", "Jackson", "38.9142", "94.3781");

  private final TomTomClient tomTomClient;
  private final LoggingSystem loggingSystem;

  @Autowired
  GeocodingLogIntegrationTest(TomTomClient tomTomClient, LoggingSystem loggingSystem) {
    this.tomTomClient = tomTomClient;
    this.loggingSystem = loggingSystem;
  }

  @BeforeEach
  void logEverything() {
    loggingSystem.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.TRACE);
    loggingSystem.setLogLevel(STAND_IN_LOGGER, LogLevel.OFF);
  }

  @AfterEach
  void reset() {
    loggingSystem.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.INFO);
    loggingSystem.setLogLevel(STAND_IN_LOGGER, null);
    GeocodingStandIn.reset();
  }

  @Test
  void AC12_theDebugLogOfTomTomHoldsNoLocationAndNoKey(CapturedOutput log) {
    GeocodingStandIn.reply(
        SEARCH,
        200,
        """
        {"results": [{"type": "Street", "matchConfidence": {"score": 1},
          "address": {"streetName": "SE Green St", "municipality": "Lee's Summit",
            "countrySecondarySubdivision": "Jackson"},
          "position": {"lat": 38.9142, "lon": -94.3781}}]}
        """);
    GeocodingStandIn.reply(
        REVERSE, 200, "{\"addresses\": [{\"address\": {\"streetName\": \"SE Green St\"}}]}");

    tomTomClient.findAddress(KEY, "SE Green St, Lee's Summit");
    tomTomClient.findNearestAddress(KEY, Coordinates.toPoint(38.9142, -94.3781));
    tomTomClient.findNearestCrossStreet(KEY, Coordinates.toPoint(38.9142, -94.3781));

    assertThat(GeocodingStandIn.requestedPaths()).hasSize(3);
    assertThat(log.getAll()).contains("DefaultRestClient").doesNotContain(PRIVATE);
  }

  @Test
  void AC12_theDebugLogOfAnErrorHoldsNoLocationAndNoKey(CapturedOutput log) {
    GeocodingStandIn.reply(SEARCH, 403, "{\"error\": \"made-up-key SE Green St\"}");

    assertThatExceptionOfType(LookupFailedException.class)
        .isThrownBy(() -> tomTomClient.findAddress(KEY, "SE Green St, Lee's Summit"));

    assertThat(log.getAll()).doesNotContain(PRIVATE);
  }
}
