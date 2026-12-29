package com.ncm.app.service.geocoding;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Asks TomTom and what3words for real, about public places only. Runs only when asked: set the two
 * {@code NCM_REAL_} variables in the shell, never in a file, and run {@code ./mvnw -pl backend test
 * -Dtest=RealGeocodingTest}. The keys are stored only in the test's own database, which is deleted
 * afterwards. Prints what was found, for a person to compare with a map. Never prints a key.
 */
@EnabledIfEnvironmentVariable(named = "NCM_REAL_TOMTOM_KEY", matches = ".+")
@EnabledIfEnvironmentVariable(named = "NCM_REAL_WHAT3WORDS_KEY", matches = ".+")
class RealGeocodingTest extends IntegrationTest {

  private static final String SCORES =
      "/search/2/geocode/{query}.json?countrySet=US,PR,GU,VI,AS,MP&limit=5&key={key}";

  private final ExternalServiceKeyService externalServiceKeyService;
  private final TestLogin testLogin;
  private final RestClient tomTomRestClient;
  private final LocationRouter locationRouter;

  /** The app's own clients ask the stand-ins of the other tests. These are copies that don't. */
  @Autowired
  RealGeocodingTest(
      ExternalServiceKeyService externalServiceKeyService,
      TestLogin testLogin,
      JsonMapper jsonMapper,
      RestClient tomTomRestClient,
      RestClient what3WordsRestClient) {
    this.externalServiceKeyService = externalServiceKeyService;
    this.testLogin = testLogin;
    this.tomTomRestClient = withBaseUrl(tomTomRestClient, "https://api.tomtom.com");
    this.locationRouter =
        new LocationRouter(
            new GeocodingService(
                new TomTomClient(this.tomTomRestClient),
                new What3WordsClient(
                    withBaseUrl(what3WordsRestClient, "https://api.what3words.com/v3")),
                externalServiceKeyService),
            jsonMapper);
  }

  @BeforeEach
  void setKeys() throws Exception {
    setKey(ExternalServiceKeyName.TOMTOM_API_KEY, "NCM_REAL_TOMTOM_KEY");
    setKey(ExternalServiceKeyName.WHAT3WORDS_API_KEY, "NCM_REAL_WHAT3WORDS_KEY");
  }

  /** The place is where the result must be, give or take a tenth of a degree (about 10 km). */
  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      textBlock =
          """
          220 SE Green St, Lee's Summit, MO 64063                | 38.91 | -94.37
          {"streets":["Douglas","Tudor"],"city":"Lee's Summit"}  | 38.94 | -94.38
          63 Calle de San Francisco, San Juan, PR 00901          | 18.47 | -66.12
          38.9142, -94.3781                                      | 38.91 | -94.38
          EM28TV                                                 | 38.90 | -94.38
          ///filled.count.soap                                   | 51.52 |  -0.20
          """)
  void findsAPlaceInEveryForm(String input, double latitude, double longitude) {
    GeocodingResult result = locationRouter.convertLocation(input);

    print(result);
    assertThat(result.hasCoordinates()).as("%s has coordinates", input).isTrue();
    assertThat(Math.abs(result.location().latLong().getY() - latitude)).isLessThan(0.1);
    assertThat(Math.abs(result.location().latLong().getX() - longitude)).isLessThan(0.1);
    assertThat(result.location().what3words()).isNotNull();
  }

  /**
   * How TomTom treats {@code &amp;} and {@code /}, and how well it says that everything matches.
   * Nothing is checked: compare the scores with the limit in {@link TomTomClient}.
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "220 SE Green St, Lee's Summit, MO 64063",
        "220 SE Gren St, Lees Sumit, MO 64063",
        "Douglas & Tudor, Lee's Summit",
        "123 1/2 N Main St, Independence, MO 64050",
        "63 Calle de San Francisco, San Juan, PR 00901",
        "99999 Nowhere Rd, Lee's Summit, MO 64063"
      })
  void printsTheMatchScores(String query) {
    print(locationRouter.convertLocation(query));
    JsonNode answer =
        LookupRequests.send(() ->
            tomTomRestClient
                .get()
                .uri(SCORES, query, System.getenv("NCM_REAL_TOMTOM_KEY"))
                .retrieve()
                .body(JsonNode.class));
    for (JsonNode found : answer.path("results")) {
      System.out.printf(
          "  score %s, %s: %s%n",
          found.path("matchConfidence").path("score").asString(),
          found.path("type").asString(),
          found.path("address").path("freeformAddress").asString());
    }
  }

  private static RestClient withBaseUrl(RestClient client, String baseUrl) {
    return client.mutate().baseUrl(baseUrl).build();
  }

  private void setKey(ExternalServiceKeyName name, String variable) throws Exception {
    SecretValue value = new SecretValue(System.getenv(variable));
    AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
    testLogin.runWithCode(admin, () -> externalServiceKeyService.updateKey(name, value));
  }

  private static void print(GeocodingResult result) {
    LocationDto location = result.location();
    System.out.printf(
        "%n%s%n  point (longitude latitude): %s%n  address: %s, %s, %s, county %s%n"
            + "  cross street: %s%n  what3words: %s%n  grid square: %s%n  missing: %s%n",
        result.input(),
        location.latLong(),
        location.streetAddress(),
        location.city(),
        location.state(),
        location.county(),
        location.crossStreet(),
        location.what3words(),
        location.gridSquare(),
        result.failures());
  }
}
