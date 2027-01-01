package com.ncm.app.dto.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * A frequency that a Group often uses.
 *
 * @param bandName also for a Band of another manager, which the User can't choose
 */
public record GroupFrequencyResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID bandId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String bandName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String frequency,
    String backupFrequency) {}
