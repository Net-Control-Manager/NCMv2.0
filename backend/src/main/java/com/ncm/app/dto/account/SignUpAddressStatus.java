package com.ncm.app.dto.account;

/**
 * Whether an email address can sign up. Reveals who has an account, so only the owner of the
 * address may learn it, by email (spec A2.2 AC8).
 */
public enum SignUpAddressStatus {
  FREE,
  /** Also the address of a suspended User. */
  IN_USE,
  /** An Admin can restore the account, but the address can't sign up again (spec A2.2 AC16). */
  DELETED
}
