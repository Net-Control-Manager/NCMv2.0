package com.ncm.app.config.security;

/** The kinds of code that the second login step accepts. */
public enum SecondFactorMethod {
  TOTP,
  RECOVERY_CODE,
  /** Only for Users (spec A2.2 AC5). */
  EMAIL
}
