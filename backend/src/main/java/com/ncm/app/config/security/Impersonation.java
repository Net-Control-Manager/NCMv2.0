package com.ncm.app.config.security;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.web.authentication.switchuser.SwitchUserGrantedAuthority;

/**
 * An Admin who acts as a User (spec A2.7 AC9 to AC13). Such a login has neither a role nor a login
 * factor, so every rule refuses it that doesn't name {@link #AUTHORITY} itself.
 *
 * @param adminLogin the Admin's own login, to return to
 */
public record Impersonation(Authentication adminLogin, Instant startedAt) {

  static final String AUTHORITY = "IMPERSONATED_USER";

  /** From the start, however active the Admin is. */
  private static final Duration LIMIT = Duration.ofMinutes(30);

  /** Says only when it started. */
  private static final String START = "IMPERSONATION_START";

  static Authentication loginAs(AccountName user, Authentication adminLogin) {
    return UsernamePasswordAuthenticationToken.authenticated(
        user.toString(),
        null,
        List.of(
            new SwitchUserGrantedAuthority(AUTHORITY, adminLogin),
            FactorGrantedAuthority.fromAuthority(START)));
  }

  static Optional<Impersonation> findIn(Authentication login) {
    return authorities(login, SwitchUserGrantedAuthority.class)
        .findFirst()
        .map(admin -> new Impersonation(admin.getSource(), startOf(login)));
  }

  public AccountName admin() {
    return AccountName.parse(adminLogin.getName());
  }

  /** Zero or less when the time is over. */
  public Duration timeLeft() {
    return Duration.between(Instant.now(), startedAt.plus(LIMIT));
  }

  private static Instant startOf(Authentication login) {
    return authorities(login, FactorGrantedAuthority.class)
        .filter(authority -> START.equals(authority.getAuthority()))
        .map(FactorGrantedAuthority::getIssuedAt)
        .findFirst()
        .orElseThrow();
  }

  private static <T> Stream<T> authorities(Authentication login, Class<T> type) {
    return login.getAuthorities().stream().filter(type::isInstance).map(type::cast);
  }
}
