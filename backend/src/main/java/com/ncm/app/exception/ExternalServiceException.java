package com.ncm.app.exception;

import lombok.Getter;

/**
 * An external service, such as the email provider, failed. Becomes HTTP 502 with the given
 * machine-readable code. The message reaches the caller, so it never quotes the service's own
 * error.
 */
@Getter
public class ExternalServiceException extends RuntimeException {

  private final String code;

  public ExternalServiceException(String code, String message) {
    super(message);
    this.code = code;
  }
}
