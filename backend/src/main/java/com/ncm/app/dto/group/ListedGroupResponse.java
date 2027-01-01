package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A Group in the list of all Groups (spec A3.7 AC1).
 *
 * @param groupType the name of its Group Type
 * @param activeManagerCount without suspended and deleted accounts
 */
public record ListedGroupResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String groupType,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant dateAdded,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int activeManagerCount,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isDeleted) {}
