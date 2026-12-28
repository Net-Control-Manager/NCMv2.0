package com.ncm.app.dto;

/** The kinds of code that an account can choose from at the second login step. */
public enum SecondStepMethod {
  TOTP,
  RECOVERY_CODE,
  /** Only for Users (spec A2.2 AC5). The code is sent when the User asks for it. */
  EMAIL
}
