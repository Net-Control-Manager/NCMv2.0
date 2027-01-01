package com.ncm.app.util.validators;

import java.util.regex.Pattern;

/**
 * Whether braces in the default name of a net are only those of the five variables (spec A3.4 AC3).
 * A single brace is refused too, because it is most likely a mistyped variable.
 */
public final class DefaultNetNameValidator {

  private static final Pattern VARIABLE = Pattern.compile("\\{(?:group|groupcall|type|date|freq)}");
  private static final Pattern BRACE = Pattern.compile("[{}]");

  private DefaultNetNameValidator() {}

  public static boolean isValid(String defaultNetName) {
    return !BRACE.matcher(VARIABLE.matcher(defaultNetName).replaceAll("")).find();
  }
}
