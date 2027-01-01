package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/** An invitation that the User can accept or decline (spec A3.2 AC11). */
public record GroupInvitationResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String groupName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String groupCallsign,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant expiresAt) {}
