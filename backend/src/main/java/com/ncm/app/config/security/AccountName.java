package com.ncm.app.config.security;

import java.util.Locale;
import java.util.UUID;

/**
 * The name Spring Security knows an account by, written as {@code user:<id>} or {@code admin:<id>}.
 * It keeps a User and an Admin with the same email address apart, and keeps the address itself out
 * of the session table.
 */
public record AccountName(AccountKind kind, UUID id) {

  private static final String SEPARATOR = ":";

  public static AccountName parse(String name) {
    String[] parts = name.split(SEPARATOR, 2);
    return new AccountName(
        AccountKind.valueOf(parts[0].toUpperCase(Locale.ROOT)), UUID.fromString(parts[1]));
  }

  @Override
  public String toString() {
    return kind.name().toLowerCase(Locale.ROOT) + SEPARATOR + id;
  }
}
