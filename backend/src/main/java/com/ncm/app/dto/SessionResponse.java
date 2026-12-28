package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** The visitor, and the login step they still owe. Until then they can do nothing else. */
public record SessionResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) VisitorType visitor,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LoginStep owedStep) {}
