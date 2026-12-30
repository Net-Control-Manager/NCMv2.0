package com.ncm.app.dto.account;

/** A User can be suspended and deleted at the same time, and is active only without both. */
public enum UserStatus {
  ACTIVE,
  SUSPENDED,
  DELETED
}
