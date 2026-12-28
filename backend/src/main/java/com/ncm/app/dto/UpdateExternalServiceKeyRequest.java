package com.ncm.app.dto;

import jakarta.validation.constraints.NotNull;

/** A new value for an External Service Key. No response ever contains it. */
public record UpdateExternalServiceKeyRequest(@NotNull SecretValue value) {}
