package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotNull;

/**
 * Sent after opening the link in the email to the new address (spec A2.2 AC15).
 *
 * @param token the part of the link after {@code #}
 */
public record ConfirmEmailChangeRequest(@NotNull SecretValue token) {}
