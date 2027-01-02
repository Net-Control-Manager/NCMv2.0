package com.ncm.app.service.email;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The emails that someone can have sent to others, each counted separately: per address (A2.2
 * AC25), or per account where the comment says so.
 */
@Getter
@RequiredArgsConstructor
public enum LimitedEmail {
  SIGN_UP(3),
  USER_PASSWORD_RESET(3),
  ADMIN_PASSWORD_RESET(3),
  TWO_FACTOR_CODE(10),
  EMAIL_CHANGE(3),
  /** Spec A3.2 AC12. */
  GROUP_INVITATION(3),
  /** Per User who gets it, because they were added by their callsign and not by their address. */
  GROUP_MANAGER_NOTICE(3),
  /** Per User or Admin who sends one of the two above (spec A3.2 AC12). */
  GROUP_INVITATIONS_BY_USER(20),
  /** Per User who gets it (spec A3.3 AC7). */
  GROUP_DELETED_NOTICE(10);

  private final int maxPerHour;
}
