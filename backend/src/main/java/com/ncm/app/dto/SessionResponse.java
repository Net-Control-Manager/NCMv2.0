package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SessionResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) VisitorType visitor) {}
