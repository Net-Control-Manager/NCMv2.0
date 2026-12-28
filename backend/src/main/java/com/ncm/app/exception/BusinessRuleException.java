package com.ncm.app.exception;

import lombok.Getter;

/** A business rule was broken. Becomes HTTP 422 with the given machine-readable code. */
@Getter
public class BusinessRuleException extends RuntimeException {

  private final String code;

  public BusinessRuleException(String code, String message) {
    super(message);
    this.code = code;
  }
}
