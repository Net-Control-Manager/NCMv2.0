package com.ncm.app.dto.account;

/**
 * What a one-use link was for.
 *
 * @param holder an account name, or the email address of someone who has no account yet
 * @param newEmail only for an email change, otherwise null
 */
public record UsedLink(String holder, String newEmail) {}
