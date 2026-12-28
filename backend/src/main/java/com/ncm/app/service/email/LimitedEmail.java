package com.ncm.app.service.email;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The emails that anyone can have sent to an address, each counted separately (A2.2 AC25). */
@Getter
@RequiredArgsConstructor
public enum LimitedEmail {
  SIGN_UP(3),
  USER_PASSWORD_RESET(3),
  ADMIN_PASSWORD_RESET(3),
  TWO_FACTOR_CODE(10),
  EMAIL_CHANGE(3);

  private final int maxPerHour;
}
