package com.ncm.app.config.security;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.RequiredFactor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.FactorGrantedAuthority;

/**
 * How someone proved who they are. A session keeps each factor as an authority, with the time it
 * was given.
 */
@RequiredArgsConstructor
public enum LoginFactor {
  /** Given by Spring Security itself when it accepts a password. */
  PASSWORD(FactorGrantedAuthority.PASSWORD_AUTHORITY),
  CODE("FACTOR_CODE");

  private final String authority;

  public GrantedAuthority grantedNow() {
    return FactorGrantedAuthority.fromAuthority(authority);
  }

  public RequiredFactor required() {
    return RequiredFactor.withAuthority(authority).build();
  }

  public RequiredFactor requiredWithin(Duration time) {
    return RequiredFactor.withAuthority(authority).validDuration(time).build();
  }
}
