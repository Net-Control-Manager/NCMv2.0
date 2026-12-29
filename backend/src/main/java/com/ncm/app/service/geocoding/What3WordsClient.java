package com.ncm.app.service.geocoding;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.util.Coordinates;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Point;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException.BadRequest;
import org.springframework.web.client.RestClient;

/**
 * Converts what3words addresses with version 3 of its API (https://developer.what3words.com). Its
 * terms ask for a new request each time, so nothing is cached. Every method throws {@link
 * LookupFailedException}.
 */
@Component
@RequiredArgsConstructor
class What3WordsClient {

  private static final String API_KEY_HEADER = "X-Api-Key";
  private static final String TO_COORDINATES = "/convert-to-coordinates?words={words}";
  private static final String TO_WORDS =
      "/convert-to-3wa?coordinates={latitude},{longitude}&language=en";

  /** The error code for three words that aren't an address. */
  private static final String BAD_WORDS = "\"BadWords\"";

  private final RestClient what3WordsRestClient;

  /** The coordinates of an address, and the address as what3words writes it. */
  LocationDto findCoordinates(SecretValue key, String what3words) {
    Reply reply = send(key, TO_COORDINATES, what3words);
    Point point = Coordinates.toPoint(reply.coordinates().lat(), reply.coordinates().lng());
    return new LocationDto(point, null, null, null, null, null, reply.words(), null);
  }

  /** The English address of a point. */
  String findWords(SecretValue key, Point point) {
    return send(
            key,
            TO_WORDS,
            Coordinates.toPlainText(point.getY()),
            Coordinates.toPlainText(point.getX()))
        .words();
  }

  private Reply send(SecretValue key, String uri, Object... values) {
    Reply reply =
        LookupRequests.send(() -> {
          try {
            return what3WordsRestClient
                .get()
                .uri(uri, values)
                .header(API_KEY_HEADER, key.value())
                .retrieve()
                .body(Reply.class);
          } catch (BadRequest exception) {
            throw exception.getResponseBodyAsString().contains(BAD_WORDS)
                ? LookupFailedException.notFound(HttpStatus.BAD_REQUEST.value())
                : exception;
          }
        });
    if (reply.coordinates() == null || reply.words() == null) {
      throw LookupFailedException.unavailable();
    }
    return reply;
  }

  private record Reply(Position coordinates, String words) {}

  private record Position(double lat, double lng) {}
}
