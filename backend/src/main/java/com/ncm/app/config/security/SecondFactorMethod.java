package com.ncm.app.config.security;

/** The kinds of code that the second login step accepts. */
public enum SecondFactorMethod {
  TOTP,
  RECOVERY_CODE
}
