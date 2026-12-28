package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the token of a one-use link from the text of an email. */
final class LinkTokens {

  private static final Pattern TOKEN = Pattern.compile("#([0-9a-f]{64})");

  private LinkTokens() {}

  static String tokenIn(String text) {
    Matcher matcher = TOKEN.matcher(text);
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }
}
