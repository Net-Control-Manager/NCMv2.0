package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A Group Type, Net Type or Band that a User can choose.
 *
 * @param isDefault false for one of the User's own
 */
public record DefaultOrCustomEntryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isDefault) {}
