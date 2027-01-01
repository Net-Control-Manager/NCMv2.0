package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * A Group with its details.
 *
 * @param groupType the name of its Group Type
 */
public record GroupResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String groupType,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    String website,
    String description,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        List<GroupFrequencyResponse> frequencies) {}
