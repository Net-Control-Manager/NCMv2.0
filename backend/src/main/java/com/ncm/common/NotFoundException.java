package com.ncm.common;

/** The requested thing does not exist. Becomes HTTP 404. */
public class NotFoundException extends RuntimeException {

  public NotFoundException(String message) {
    super(message);
  }
}
