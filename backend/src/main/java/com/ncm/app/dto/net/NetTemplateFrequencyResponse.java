package com.ncm.app.dto.net;

import io.swagger.v3.oas.annotations.media.Schema;

/** A frequency of a Net Template. */
public record NetTemplateFrequencyResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) NamedEntryResponse band,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String frequency,
    String backupFrequency) {}
