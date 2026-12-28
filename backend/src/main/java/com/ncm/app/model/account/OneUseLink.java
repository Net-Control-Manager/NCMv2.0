package com.ncm.app.model.account;

import java.time.Instant;

/**
 * A one-use link as stored: never with its token, only with the token's hash.
 *
 * @param holder an account name, or the email address of someone who has no account yet
 * @param newEmail only for an email change, otherwise null
 */
public record OneUseLink(
    String tokenHash, LinkPurpose purpose, String holder, String newEmail, Instant expiresAt) {}
