package com.ncm.app.dto.net;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A Band or Net Type where it is used. Also one that the User couldn't choose. */
public record NamedEntryResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}
