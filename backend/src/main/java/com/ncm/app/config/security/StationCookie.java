package com.ncm.app.config.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

/**
 * The cookie that keeps this browser signed in with a callsign (ARCHITECTURE §8), for services:
 * they never touch HTTP themselves. Its token is not a login: Spring Security never sees it, so it
 * opens nothing that needs a User or an Admin.
 */
@Component
@RequiredArgsConstructor
public class StationCookie {

  static final String NAME = "__Host-NCM-STATION";

  /** The longest life that browsers allow. */
  private static final Duration LIFETIME = Duration.ofDays(400);

  // Spring puts the current request and response behind these.
  private final HttpServletRequest request;
  private final HttpServletResponse response;

  /** Whatever the browser sent, so it may be no token at all. */
  public Optional<String> getToken() {
    return Optional.ofNullable(WebUtils.getCookie(request, NAME)).map(Cookie::getValue);
  }

  /** Also starts the 400 days again for a token that the browser already has. */
  public void saveToken(String token) {
    write(token, LIFETIME);
  }

  public void clear() {
    write("", Duration.ZERO);
  }

  private void write(String value, Duration maxAge) {
    ResponseCookie cookie =
        ResponseCookie.from(NAME, value)
            .path("/")
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .maxAge(maxAge)
            .build();
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
  }
}
