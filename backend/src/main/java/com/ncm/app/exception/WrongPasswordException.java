package com.ncm.app.exception;

import org.springframework.security.core.AuthenticationException;

/** A refused password login. The same for an unknown address, so it reveals nothing. */
public class WrongPasswordException extends AuthenticationException {

  public WrongPasswordException() {
    super("The email address or password isn't right.");
  }
}
