package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotNull;

/**
 * What someone enters after opening their password reset link (spec A2.2 AC13).
 *
 * @param token the part of the link after {@code #}
 */
public record CompletePasswordResetRequest(
    @NotNull SecretValue token, @NotNull SecretValue password) {}
