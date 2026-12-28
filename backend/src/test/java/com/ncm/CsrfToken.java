package com.ncm;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.stream.Stream;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Sends a CSRF token the way the frontend does: the cookie's value again in a header.
 *
 * <p>Spring's own {@code csrf()} is not used: it replaces the app's token storage for every later
 * test that shares the application context.
 */
public final class CsrfToken {

  private static final String VALUE = "csrf-token-of-the-test";

  private CsrfToken() {}

  public static RequestPostProcessor csrfToken() {
    return request -> {
      Cookie cookie = new Cookie("XSRF-TOKEN", VALUE);
      request.setCookies(
          Stream.concat(cookiesOf(request), Stream.of(cookie)).toArray(Cookie[]::new));
      request.addHeader("X-XSRF-TOKEN", VALUE);
      return request;
    };
  }

  private static Stream<Cookie> cookiesOf(HttpServletRequest request) {
    return Stream.ofNullable(request.getCookies()).flatMap(Arrays::stream);
  }
}
