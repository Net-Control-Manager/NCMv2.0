package com.ncm.app.util;

public final class Texts {

  private Texts() {}

  /** Without the spaces around it. An empty text is the same as a missing one. */
  public static String stripToNull(String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }
}
