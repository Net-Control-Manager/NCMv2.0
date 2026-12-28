package com.ncm.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * The visitor, and the login step they still owe. Until then they can do nothing else.
 *
 * @param secondStepMethods the kinds of 2FA code this account can use; empty without 2FA
 */
public record SessionResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) VisitorType visitor,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LoginStep owedStep,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        List<SecondStepMethod> secondStepMethods) {}
