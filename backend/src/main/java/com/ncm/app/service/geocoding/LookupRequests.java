package com.ncm.app.service.geocoding;

import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.web.client.HttpClientErrorException.TooManyRequests;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Sends requests to the geocoding services, with the same rules for failures. */
final class LookupRequests {

  private static final Duration PAUSE_BEFORE_RETRY = Duration.ofSeconds(1);

  private LookupRequests() {}

  /** Throws only {@link LookupFailedException}, without anything of the original exception. */
  static <T> T send(Supplier<T> request) {
    try {
      T answer = sendAgainIfTooFast(request);
      if (answer == null) {
        throw LookupFailedException.unavailable();
      }
      return answer;
    } catch (RestClientResponseException exception) {
      throw LookupFailedException.unavailable(exception.getStatusCode().value());
    } catch (RestClientException | IllegalArgumentException exception) {
      // The second one comes from a key with characters that can't be sent, and quotes it.
      throw LookupFailedException.unavailable();
    }
  }

  /** Both services limit the number of requests in one second. */
  private static <T> T sendAgainIfTooFast(Supplier<T> request) {
    try {
      return request.get();
    } catch (TooManyRequests exception) {
      pause();
      return request.get();
    }
  }

  private static void pause() {
    try {
      Thread.sleep(PAUSE_BEFORE_RETRY);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw LookupFailedException.unavailable();
    }
  }
}
