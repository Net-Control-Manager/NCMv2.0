package com.ncm.app.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Ends a session that has reached its account's age limit, however active it is (spec A2.1 AC5).
 * Spring Session only knows idle limits. The age counts from the login, which starts a new session.
 */
class SessionAgeLimitFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    HttpSession session = request.getSession(false);
    if (session != null && isTooOld(session)) {
      session.invalidate();
      SecurityContextHolder.clearContext();
    }
    filterChain.doFilter(request, response);
  }

  private static boolean isTooOld(HttpSession session) {
    Duration age = Duration.between(Instant.ofEpochMilli(session.getCreationTime()), Instant.now());
    return loggedInAgeLimit().filter(limit -> age.compareTo(limit) >= 0).isPresent();
  }

  private static Optional<Duration> loggedInAgeLimit() {
    return AccountSessions.accountInPerson().map(account -> account.kind().getAgeLimit());
  }
}
