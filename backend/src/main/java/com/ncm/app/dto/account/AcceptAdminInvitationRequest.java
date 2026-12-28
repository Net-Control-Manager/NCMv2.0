package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotNull;

/**
 * What an invited Admin enters after opening their link (spec A2.2 AC6).
 *
 * @param token the part of the link after {@code #}
 */
public record AcceptAdminInvitationRequest(
    @NotNull SecretValue token, @NotNull SecretValue password) {}
