package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ncm.app.dto.location.GeocodingFailure;
import com.ncm.app.dto.location.GeocodingFailureReason;
import com.ncm.app.dto.location.LocationForm;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.CannotGetJdbcConnectionException;

/** What the integration test can't show: a database that doesn't answer. */
class GeocodingServiceTest {

  private final ExternalServiceKeyService externalServiceKeyService =
      mock(ExternalServiceKeyService.class);
  private final GeocodingService geocodingService =
      new GeocodingService(
          mock(TomTomClient.class), mock(What3WordsClient.class), externalServiceKeyService);

  @Test
  void AC10_aKeyDatabaseThatDoesNotAnswerIsAFailure() {
    when(externalServiceKeyService.requireKeyValue(any()))
        .thenThrow(new CannotGetJdbcConnectionException("no answer"));

    assertThat(geocodingService.convertAddress("220 SE Green St, 64063").failures())
        .containsExactly(
            new GeocodingFailure(
                LocationForm.STREET_ADDRESS, GeocodingFailureReason.SERVICE_UNAVAILABLE));
  }
}
