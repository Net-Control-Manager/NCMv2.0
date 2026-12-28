package com.ncm.app.exception;

import org.springframework.security.core.AuthenticationException;

/**
 * Too many wrong login attempts (ARCHITECTURE §8). Also thrown for an account that doesn't exist,
 * so it reveals nothing.
 */
public class LoginPausedException extends AuthenticationException {

  public LoginPausedException() {
    super("Too many wrong attempts. Try again in 15 minutes.");
  }
}
