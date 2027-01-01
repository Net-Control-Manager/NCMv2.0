package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A Preamble or a Closing of a Group.
 *
 * @param text HTML with only the allowed formatting (spec A3.5 AC4)
 * @param version to send with a change, so that it never overwrites a change made meanwhile
 */
public record GroupTextResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String text,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant dateAdded,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
