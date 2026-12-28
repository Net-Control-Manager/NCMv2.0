package com.ncm.app.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

/** A secret, such as an External Service Key. Its text form is masked so it never reaches a log. */
@Schema(type = "string", format = "password")
public record SecretValue(String value) {

  /** In a request, a secret is plain text and not an object. */
  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  public SecretValue {
    Objects.requireNonNull(value, "value");
  }

  @Override
  public String toString() {
    return "SecretValue[****]";
  }
}
