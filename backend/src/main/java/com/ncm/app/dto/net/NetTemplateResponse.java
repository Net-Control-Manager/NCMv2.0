package com.ncm.app.dto.net;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * A Net Template of a Group.
 *
 * @param defaultNetName with its variables, such as {@code {date}}
 * @param frequencies the first one is the primary frequency
 * @param rollCallId missing if it uses none
 * @param version to send with a change, so that it never overwrites a change made meanwhile
 */
public record NetTemplateResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String defaultNetName,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) NamedEntryResponse netType,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<NamedEntryResponse> bands,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        List<NetTemplateFrequencyResponse> frequencies,
    UUID rollCallId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
