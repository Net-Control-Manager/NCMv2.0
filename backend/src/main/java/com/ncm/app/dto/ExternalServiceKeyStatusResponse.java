package com.ncm.app.dto;

import java.time.Instant;

/** Whether a key is set and when it last changed. Never carries the value. */
public record ExternalServiceKeyStatusResponse(
    ExternalServiceKeyName name, boolean isSet, Instant updatedAt) {}
