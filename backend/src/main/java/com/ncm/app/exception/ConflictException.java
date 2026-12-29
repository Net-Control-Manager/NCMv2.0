package com.ncm.app.exception;

import lombok.Getter;

/**
 * It can't be done now because of what someone else did first. Becomes HTTP 409 with the given
 * machine-readable code.
 */
@Getter
public class ConflictException extends RuntimeException {

  private final String code;

  /** For someone else's change to the same thing. */
  public ConflictException(String message) {
    this("CONFLICT", message);
  }

  public ConflictException(String code, String message) {
    super(message);
    this.code = code;
  }
}
