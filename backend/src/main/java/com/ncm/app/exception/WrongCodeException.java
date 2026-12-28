package com.ncm.app.exception;

import org.springframework.security.core.AuthenticationException;

/** The code of the second login step is wrong or was already used. */
public class WrongCodeException extends AuthenticationException {

  public WrongCodeException() {
    super("This code isn't right, or it was already used.");
  }
}
