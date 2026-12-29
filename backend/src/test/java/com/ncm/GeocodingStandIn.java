package com.ncm;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Takes the place of TomTom and what3words, so no test ever contacts them. Answers 404 to every
 * path without a reply.
 */
public final class GeocodingStandIn {

  private static final Map<String, Reply> REPLIES = new ConcurrentHashMap<>();
  private static final List<String> REQUESTED_PATHS = new CopyOnWriteArrayList<>();
  private static final String URL = StandInServer.start(GeocodingStandIn::answer);

  private GeocodingStandIn() {}

  public static String url() {
    return URL;
  }

  /**
   * @param path the start of the decoded path, such as "/search/2/geocode/"
   */
  public static void reply(String path, int status, String json) {
    REPLIES.put(path, new Reply(status, json));
  }

  public static List<String> requestedPaths() {
    return List.copyOf(REQUESTED_PATHS);
  }

  public static void reset() {
    REPLIES.clear();
    REQUESTED_PATHS.clear();
  }

  private static void answer(HttpExchange exchange) throws IOException {
    try (exchange) {
      String path = exchange.getRequestURI().getPath();
      REQUESTED_PATHS.add(path);
      Reply reply = findReply(path);
      byte[] body = reply.json().getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().add("Content-Type", "application/json");
      exchange.sendResponseHeaders(reply.status(), body.length);
      exchange.getResponseBody().write(body);
    }
  }

  /** The longest path that fits, because "reverseGeocode" has "crossStreet" below it. */
  private static Reply findReply(String path) {
    return REPLIES.keySet().stream()
        .filter(path::startsWith)
        .max((one, other) -> Integer.compare(one.length(), other.length()))
        .map(REPLIES::get)
        .orElse(new Reply(404, "{}"));
  }

  private record Reply(int status, String json) {}
}
