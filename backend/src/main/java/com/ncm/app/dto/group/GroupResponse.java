package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * A Group with its details.
 *
 * @param groupType the name of its Group Type
 * @param groupTypeId to send with a change that leaves the Group Type as it is, because an Admin
 *     may rename it meanwhile
 * @param version of its information, to send with a change, so that it never overwrites a change
 *     made meanwhile
 * @param isDeleted always false for its managers, because only Admins see a deleted one
 * @param logoVersion another one with every new logo, and null without a logo
 */
public record GroupResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String groupType,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID groupTypeId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String callsign,
    String website,
    String description,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<GroupFrequencyResponse> frequencies,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isDeleted,
    UUID logoVersion) {}
