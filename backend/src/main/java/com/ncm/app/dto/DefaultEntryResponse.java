package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A default Group Type, Net Type or Band, for Admins (spec A3.7 AC5).
 *
 * @param version to send with a change, so that it never overwrites a change made meanwhile
 */
public record DefaultEntryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
