package com.ncm.app.service.geocoding;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.util.Coordinates;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Point;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * Finds addresses and cross streets with TomTom's Search API, version 2
 * (https://docs.tomtom.com/geocoding-api and https://docs.tomtom.com/reverse-geocoding-api).
 *
 * <p>TomTom takes the key only as a part of the web address, next to the location. So the web
 * address may never be logged, and no exception that quotes it leaves {@link LookupRequests}.
 * {@code GeocodingLogIntegrationTest} proves it. Every method throws {@link LookupFailedException}.
 */
@Component
@RequiredArgsConstructor
class TomTomClient {

  /** The US and its territories, which TomTom treats as countries (spec A2.4 §5 decision 12). */
  private static final String SEARCH =
      "/search/2/geocode/{query}.json?countrySet=US,PR,GU,VI,AS,MP&limit=5&key={key}";

  private static final String NEAREST_ADDRESS =
      "/search/2/reverseGeocode/{latitude},{longitude}.json?key={key}";
  private static final String NEAREST_CROSS_STREET =
      "/search/2/reverseGeocode/crossStreet/{latitude},{longitude}.json?limit=1&key={key}";

  private static final String CROSS_STREET = "Cross Street";

  /** Leaves out "Geography", such as a city or a ZIP area (AC11). */
  private static final Set<String> STREET_LEVEL =
      Set.of("Point Address", "Address Range", "Street", CROSS_STREET);

  /** From 0 to 1. Not yet checked with real answers (spec A2.4 §6). */
  private static final double MIN_MATCH_SCORE = 0.8;

  private final RestClient tomTomRestClient;

  LocationDto findAddress(SecretValue key, String address) {
    return search(key, address, STREET_LEVEL::contains);
  }

  /**
   * @param crossStreets such as "Douglas &amp; Tudor, Lee's Summit"
   */
  LocationDto findCrossStreets(SecretValue key, String crossStreets) {
    return search(key, crossStreets, CROSS_STREET::equals);
  }

  /** Has no coordinates, because the address can be some way from the point. */
  LocationDto findNearestAddress(SecretValue key, Point point) {
    Address address = findNearest(NEAREST_ADDRESS, key, point);
    return toLocation(null, address.street(), null, address);
  }

  /** Such as "Bryant Street &amp; The Embarcadero". */
  String findNearestCrossStreet(SecretValue key, Point point) {
    return findNearest(NEAREST_CROSS_STREET, key, point).streetName();
  }

  private LocationDto search(SecretValue key, String query, Predicate<String> isWantedType) {
    SearchReply reply =
        LookupRequests.send(() ->
            tomTomRestClient
                .get()
                .uri(SEARCH, query, key.value())
                .retrieve()
                .body(SearchReply.class));
    return Stream.ofNullable(reply.results())
        .flatMap(List::stream)
        .filter(result ->
            result.type() != null
                && isWantedType.test(result.type())
                && result.isGoodMatch()
                && result.isComplete())
        .findFirst()
        .map(TomTomClient::toLocation)
        .orElseThrow(TomTomClient::notFound);
  }

  private Address findNearest(String uri, SecretValue key, Point point) {
    ReverseReply reply =
        LookupRequests.send(() ->
            tomTomRestClient
                .get()
                .uri(uri, inDegrees(point.getY()), inDegrees(point.getX()), key.value())
                .retrieve()
                .body(ReverseReply.class));
    return Stream.ofNullable(reply.addresses())
        .flatMap(List::stream)
        .map(ReverseResult::address)
        .filter(address -> address != null && StringUtils.hasText(address.streetName()))
        .findFirst()
        .orElseThrow(TomTomClient::notFound);
  }

  /** Never in the form 1.0E-5, which Java uses for small numbers. */
  private static String inDegrees(double degrees) {
    return String.format(Locale.ROOT, "%.7f", degrees);
  }

  private static LocationDto toLocation(SearchResult result) {
    Point point = Coordinates.toPoint(result.position().lat(), result.position().lon());
    Address address = result.address();
    return CROSS_STREET.equals(result.type())
        ? toLocation(point, null, address.streetName(), address)
        : toLocation(point, address.street(), null, address);
  }

  private static LocationDto toLocation(
      Point point, String streetAddress, String crossStreet, Address address) {
    return new LocationDto(
        point,
        streetAddress,
        address.municipality(),
        address.countrySecondarySubdivision(),
        address.state(),
        crossStreet,
        null,
        null);
  }

  /** TomTom answers 200 with an empty list. */
  private static LookupFailedException notFound() {
    return LookupFailedException.notFound(HttpStatus.OK.value());
  }

  private record SearchReply(List<SearchResult> results) {}

  private record SearchResult(
      String type, MatchConfidence matchConfidence, Address address, Position position) {

    boolean isComplete() {
      return address != null && position != null;
    }

    boolean isGoodMatch() {
      return matchConfidence != null && matchConfidence.score() >= MIN_MATCH_SCORE;
    }
  }

  private record MatchConfidence(double score) {}

  private record Position(double lat, double lon) {}

  private record ReverseReply(List<ReverseResult> addresses) {}

  private record ReverseResult(Address address) {}

  private record Address(
      String streetNumber,
      String streetName,
      String municipality,
      String countrySecondarySubdivision,
      String countrySubdivision,
      String countrySubdivisionCode) {

    String street() {
      return Stream.of(streetNumber, streetName)
          .filter(StringUtils::hasText)
          .collect(Collectors.joining(" "));
    }

    String state() {
      return StringUtils.hasText(countrySubdivisionCode)
          ? countrySubdivisionCode
          : countrySubdivision;
    }
  }
}
