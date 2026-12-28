package com.ncm.app.dto;

import java.util.Objects;

/** A secret, such as an External Service Key. Its text form is masked so it never reaches a log. */
public record SecretValue(String value) {

  public SecretValue {
    Objects.requireNonNull(value, "value");
  }

  @Override
  public String toString() {
    return "SecretValue[****]";
  }
}
