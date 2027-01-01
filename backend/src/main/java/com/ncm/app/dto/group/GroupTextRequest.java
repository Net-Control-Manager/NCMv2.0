package com.ncm.app.dto.group;

import com.ncm.app.dto.RequiredLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A new Preamble or Closing, or the new content of one (spec A3.5).
 *
 * @param text HTML. Everything but the allowed formatting is removed before it is stored (AC4). Its
 *     length is checked before anything reads it, so that nobody can keep NCM busy with it
 */
public record GroupTextRequest(
    @RequiredLine @Size(max = 100) String name, @NotNull @Size(max = MAX_LENGTH) String text) {

  /** Of the HTML, so with its formatting. */
  public static final int MAX_LENGTH = 20_000;

  /** Masked, because it holds free text. */
  @Override
  public String toString() {
    return "GroupTextRequest[****]";
  }
}
