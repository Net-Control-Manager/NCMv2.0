package com.ncm.app.service.geocoding;

import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.location.CrossStreets;
import com.ncm.app.dto.location.GeocodingFailureReason;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.location.LocationForm;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import com.ncm.app.util.Coordinates;
import com.ncm.app.util.GridSquares;
import com.ncm.app.util.validators.GridSquareValidator;
import com.ncm.app.util.validators.What3WordsValidator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Point;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Converts a location of any form into all the others (spec A2.4 §3.3). The coordinates come first,
 * and the missing forms are looked up from them. A failed lookup is never thrown: the result says
 * what is missing and why (AC10).
 *
 * <p>Refuses to run in a transaction, like the emails (decision 0003), because one location can
 * take many seconds. Commit first, or convert before the transaction starts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.NEVER)
public class GeocodingService {

  private final TomTomClient tomTomClient;
  private final What3WordsClient what3WordsClient;
  private final ExternalServiceKeyService externalServiceKeyService;

  /** AC7. Only in the US and its territories, on one line, with the city and state or ZIP. */
  public GeocodingResult convertAddress(String address) {
    return convert(
        address, LocationForm.STREET_ADDRESS, () -> tomTomClient.findAddress(tomTomKey(), address));
  }

  /**
   * AC7. Only in the US and its territories. Needs two streets and a city.
   *
   * @param input as it was received
   */
  public GeocodingResult convertCrossStreets(String input, CrossStreets crossStreets) {
    if (!isComplete(crossStreets)) {
      return Attempts.refuse(input, LocationForm.CROSS_STREET);
    }
    String query = String.join(" & ", crossStreets.streets()) + ", " + crossStreets.city();
    return convert(
        input, LocationForm.CROSS_STREET, () -> tomTomClient.findCrossStreets(tomTomKey(), query));
  }

  /** AC7. */
  public GeocodingResult convertWhat3Words(String what3words) {
    if (!What3WordsValidator.isValid(what3words)) {
      return Attempts.refuse(what3words, LocationForm.WHAT3WORDS);
    }
    return convert(
        what3words,
        LocationForm.WHAT3WORDS,
        () -> what3WordsClient.findCoordinates(what3WordsKey(), what3words));
  }

  /** AC7: uses the centre of the square, and keeps the square as it was given. */
  public GeocodingResult convertGridSquare(String gridSquare) {
    if (!GridSquareValidator.isValid(gridSquare)) {
      return Attempts.refuse(gridSquare, LocationForm.GRID_SQUARE);
    }
    Point center = GridSquares.centerOf(gridSquare);
    return complete(
        new LocationDto(
            center, null, null, null, null, null, null, gridSquare.toUpperCase(Locale.ROOT)),
        new Attempts(gridSquare));
  }

  /**
   * AC7.
   *
   * @param input as it was typed or received
   */
  public GeocodingResult convertCoordinates(String input, Point point) {
    if (!Coordinates.areInRange(point)) {
      return Attempts.refuse(input, LocationForm.COORDINATES);
    }
    return complete(
        new LocationDto(point, null, null, null, null, null, null, null), new Attempts(input));
  }

  /** Whether what3words can be asked. A key that is set but can't be read counts as set. */
  public boolean hasWhat3WordsKey() {
    try {
      what3WordsKey();
      return true;
    } catch (LookupFailedException exception) {
      return exception.getReason() != GeocodingFailureReason.KEY_MISSING;
    }
  }

  private GeocodingResult convert(String input, LocationForm form, Supplier<LocationDto> lookup) {
    Attempts attempts = new Attempts(input);
    return attempts
        .lookUp(form, lookup)
        .map(found -> complete(found, attempts))
        .orElseGet(() -> attempts.toResult(LocationDto.UNKNOWN));
  }

  /** Looks up only what isn't known yet. An address was found together with its city and state. */
  private GeocodingResult complete(LocationDto known, Attempts attempts) {
    Point point = known.latLong();
    LocationDto address =
        known.streetAddress() != null
            ? known
            : attempts
                .lookUp(
                    LocationForm.STREET_ADDRESS,
                    () -> tomTomClient.findNearestAddress(tomTomKey(), point))
                .orElse(LocationDto.UNKNOWN);
    return attempts.toResult(
        new LocationDto(
            point,
            address.streetAddress(),
            firstKnown(known.city(), address.city()),
            firstKnown(known.county(), address.county()),
            firstKnown(known.state(), address.state()),
            crossStreet(known, attempts),
            what3words(known, attempts),
            firstKnown(known.gridSquare(), GridSquares.fromPoint(point))));
  }

  private String crossStreet(LocationDto known, Attempts attempts) {
    return firstKnownOrFound(
        known.crossStreet(),
        () ->
            attempts.lookUp(
                LocationForm.CROSS_STREET,
                () -> tomTomClient.findNearestCrossStreet(tomTomKey(), known.latLong())));
  }

  private String what3words(LocationDto known, Attempts attempts) {
    return firstKnownOrFound(
        known.what3words(),
        () ->
            attempts.lookUp(
                LocationForm.WHAT3WORDS,
                () -> what3WordsClient.findWords(what3WordsKey(), known.latLong())));
  }

  private static String firstKnown(String known, String other) {
    return firstKnownOrFound(known, () -> Optional.ofNullable(other));
  }

  private static String firstKnownOrFound(String known, Supplier<Optional<String>> other) {
    return Optional.ofNullable(known).or(other).orElse(null);
  }

  private static boolean isComplete(CrossStreets crossStreets) {
    List<String> streets = crossStreets.streets();
    return streets != null
        && streets.size() == 2
        && streets.stream().allMatch(StringUtils::hasText)
        && StringUtils.hasText(crossStreets.city());
  }

  private SecretValue tomTomKey() {
    return requireKey(ExternalServiceKeyName.TOMTOM_API_KEY);
  }

  private SecretValue what3WordsKey() {
    return requireKey(ExternalServiceKeyName.WHAT3WORDS_API_KEY);
  }

  private SecretValue requireKey(ExternalServiceKeyName name) {
    try {
      return externalServiceKeyService.requireKeyValue(name);
    } catch (BusinessRuleException exception) {
      throw LookupFailedException.keyMissing();
    } catch (IllegalStateException | DataAccessException exception) {
      // It can't be decrypted, or its database doesn't answer.
      log.error("{} can't be read: {}", name, ExceptionSummary.withoutMessages(exception));
      throw LookupFailedException.keyUnreadable();
    }
  }
}
