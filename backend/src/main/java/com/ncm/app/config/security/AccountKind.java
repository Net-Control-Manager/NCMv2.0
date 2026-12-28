package com.ncm.app.config.security;

import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The two separate kinds of account, and how long their sessions last (spec A2.1 AC5). */
@Getter
@RequiredArgsConstructor
public enum AccountKind {
  USER(Duration.ofDays(30), null),
  ADMIN(Duration.ofMinutes(30), Duration.ofHours(8));

  private final Duration idleLimit;

  /** The longest a session may last in any case, or null for no such limit. */
  private final Duration ageLimit;
}
