package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A Group on the page "My Groups" (spec A3.2 AC2).
 *
 * @param logoVersion another one with every new logo, and null without a logo
 */
public record GroupSummaryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    UUID logoVersion) {}
