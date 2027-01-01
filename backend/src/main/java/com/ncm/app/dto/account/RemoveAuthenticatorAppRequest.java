package com.ncm.app.dto.account;

import jakarta.validation.constraints.AssertTrue;

/**
 * Asks to remove the authenticator app of a User (spec A2.7 AC7).
 *
 * @param isIdentityChecked the Admin confirms that they checked who the User is
 */
public record RemoveAuthenticatorAppRequest(
    @AssertTrue(message = "Check first who the User is.") boolean isIdentityChecked) {}
