package com.ncm;

import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Enters made-up TomTom and what3words keys, and lets the stand-in find one location. */
@Component
@RequiredArgsConstructor
public class TestGeocoding {

  public static final String KEY = "made-up-key";
  public static final String SEARCH = "/search/2/geocode/";
  public static final String REVERSE = "/search/2/reverseGeocode/";
  public static final String NEAREST_CROSS_STREET = "/search/2/reverseGeocode/crossStreet/";
  public static final String TO_COORDINATES = "/convert-to-coordinates";
  public static final String TO_WORDS = "/convert-to-3wa";

  private static final String ADDRESS =
      """
      "address": {"streetNumber": "220", "streetName": "SE Green St",
        "municipality": "Lee's Summit", "countrySecondarySubdivision": "Jackson",
        "countrySubdivision": "MO"}
      """;
  private static final String CROSS_STREET =
      """
      "address": {"streetName": "Douglas St & Tudor Rd", "municipality": "Lee's Summit",
        "countrySecondarySubdivision": "Jackson", "countrySubdivision": "MO"}
      """;
  private static final String WHAT3WORDS =
      """
      {"coordinates": {"lat": 38.9142, "lng": -94.3781}, "words": "filled.count.soap"}
      """;

  private final TestLogin testLogin;
  private final ExternalServiceKeyService externalServiceKeyService;
  private final ConfigDatabase configDatabase;

  public void setKeys() throws Exception {
    testLogin.runWithCode(
        new AccountName(AccountKind.ADMIN, UUID.randomUUID()),
        () -> {
          externalServiceKeyService.updateKey(
              ExternalServiceKeyName.TOMTOM_API_KEY, new SecretValue(KEY));
          externalServiceKeyService.updateKey(
              ExternalServiceKeyName.WHAT3WORDS_API_KEY, new SecretValue(KEY));
        });
  }

  /** Every lookup finds the same place: 220 SE Green St, near Douglas St and Tudor Rd. */
  public void everythingIsFound() {
    GeocodingStandIn.reply(SEARCH, 200, searchReply("Point Address", ADDRESS));
    GeocodingStandIn.reply(
        SEARCH + "Douglas & Tudor", 200, searchReply("Cross Street", CROSS_STREET));
    GeocodingStandIn.reply(REVERSE, 200, "{\"addresses\": [{" + ADDRESS + "}]}");
    GeocodingStandIn.reply(NEAREST_CROSS_STREET, 200, "{\"addresses\": [{" + CROSS_STREET + "}]}");
    GeocodingStandIn.reply(TO_COORDINATES, 200, WHAT3WORDS);
    GeocodingStandIn.reply(TO_WORDS, 200, WHAT3WORDS);
  }

  /** Call it after {@link #everythingIsFound}. */
  public void everythingIsFoundWithoutACounty() {
    String address = ADDRESS.replace("\"countrySecondarySubdivision\": \"Jackson\",", "");
    GeocodingStandIn.reply(SEARCH, 200, searchReply("Point Address", address));
  }

  /** As after a change of the key that encrypts them. */
  public void makeKeysUnreadable() {
    configDatabase
        .jdbcClient()
        .sql(
            "UPDATE external_service_key SET ciphertext = nonce"
                + " WHERE key_name IN ('TOMTOM_API_KEY', 'WHAT3WORDS_API_KEY')")
        .update();
  }

  /** As before an Admin enters them. */
  public void removeKeys() {
    configDatabase
        .jdbcClient()
        .sql(
            "DELETE FROM external_service_key"
                + " WHERE key_name IN ('TOMTOM_API_KEY', 'WHAT3WORDS_API_KEY')")
        .update();
  }

  public void removeWhat3WordsKey() {
    configDatabase
        .jdbcClient()
        .sql("DELETE FROM external_service_key WHERE key_name = 'WHAT3WORDS_API_KEY'")
        .update();
  }

  public void reset() {
    removeKeys();
    GeocodingStandIn.reset();
  }

  private static String searchReply(String type, String address) {
    return """
    {"results": [{"type": "%s", "matchConfidence": {"score": 1}, %s,
      "position": {"lat": 38.9142, "lon": -94.3781}}]}
    """
        .formatted(type, address);
  }
}
