package com.ncm.app.dto.net;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A Band or Net Type where it is used. Also one that the User couldn't choose.
 *
 * @param isRemoved whether it stays only where it is used, and can't be chosen anywhere else (spec
 *     A3.7 AC5)
 */
public record NamedEntryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isRemoved) {}
