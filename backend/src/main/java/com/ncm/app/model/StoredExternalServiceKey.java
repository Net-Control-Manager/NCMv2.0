package com.ncm.app.model;

import java.time.Instant;

/** An External Service Key as stored in {@code ncm_config}: encrypted, never in plain text. */
public record StoredExternalServiceKey(
    String keyName, byte[] nonce, byte[] ciphertext, Instant updatedAt) {}
