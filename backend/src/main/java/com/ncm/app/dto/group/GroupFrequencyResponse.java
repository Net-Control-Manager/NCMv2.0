package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A frequency that a Group often uses.
 *
 * @param bandName also for a Band that the User couldn't choose, because another manager typed it
 * @param version to send with a change, so that it never overwrites a change made meanwhile. A
 *     frequency that moves to another place gets a new one too
 */
public record GroupFrequencyResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID bandId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String bandName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String frequency,
    String backupFrequency,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
