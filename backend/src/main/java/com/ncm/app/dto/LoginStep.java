package com.ncm.app.dto;

/** What someone must still do before their login counts (spec A2.1 AC13, AC20). */
public enum LoginStep {
  NONE,
  /** A new Admin must choose a password, enter their name and set up TOTP (spec A2.2 AC2). */
  ADMIN_SETUP,
  SECOND_FACTOR
}
