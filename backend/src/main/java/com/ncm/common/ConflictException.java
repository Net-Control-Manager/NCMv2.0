package com.ncm.common;

/** Someone else changed the same thing first. Becomes HTTP 409. */
public class ConflictException extends RuntimeException {

  public ConflictException(String message) {
    super(message);
  }
}
