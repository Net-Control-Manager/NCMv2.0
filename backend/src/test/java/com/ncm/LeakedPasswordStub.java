package com.ncm;

import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;
import org.springframework.stereotype.Component;

/** Replaces Have I Been Pwned, so tests never call it. Knows one leaked password. */
@Primary
@Component
public class LeakedPasswordStub implements CompromisedPasswordChecker {

  public static final String LEAKED_PASSWORD = "leaked-password-for-tests";

  @Override
  public CompromisedPasswordDecision check(String password) {
    return new CompromisedPasswordDecision(LEAKED_PASSWORD.equals(password));
  }
}
