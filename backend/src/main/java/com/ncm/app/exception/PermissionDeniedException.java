package com.ncm.app.exception;

/** The caller may not do this. Becomes HTTP 403. */
public class PermissionDeniedException extends RuntimeException {

  public PermissionDeniedException(String message) {
    super(message);
  }
}
