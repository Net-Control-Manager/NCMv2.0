package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.app.dto.location.GeocodingResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class LocationRouterIntegrationTest extends IntegrationTest {

  private final LocationRouter router;
  private final TestGeocoding testGeocoding;

  @Autowired
  LocationRouterIntegrationTest(LocationRouter router, TestGeocoding testGeocoding) {
    this.router = router;
    this.testGeocoding = testGeocoding;
  }

  @BeforeEach
  void everythingWorks() throws Exception {
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
  }

  @AfterEach
  void reset() {
    testGeocoding.reset();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "38.9142, -94.3781",
        "EM28TV",
        "///filled.count.soap",
        "220 SE Green St, Lee's Summit MO",
        "{\"streets\":[\"Douglas\",\"Tudor\"], \"city\": \"Lee's Summit\"}",
      })
  void AC9_anyOfTheFiveFormsGivesACompleteLocation(String input) {
    GeocodingResult result = router.convertLocation(input);

    assertThat(result.input()).isEqualTo(input);
    assertThat(result.failures()).isEmpty();
    assertThat(result.location()).hasNoNullFieldsOrProperties();
    assertThat(result.location().gridSquare()).isEqualTo("EM28TV");
  }
}
