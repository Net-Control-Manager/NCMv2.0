package com.ncm.app.dto.net;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * A Roll Call of a Group.
 *
 * @param callsigns in the order in which they are called
 * @param version to send with a change, so that it never overwrites a change made meanwhile
 */
public record RollCallResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> callsigns,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
