package com.ncm.app.service.email;

import java.time.Instant;

/** An email that {@link EmailLimitService} allowed and counted. */
public record CountedEmail(String limitKey, Instant countedAt) {}
