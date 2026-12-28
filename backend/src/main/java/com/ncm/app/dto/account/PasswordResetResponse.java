package com.ncm.app.dto.account;

import com.ncm.app.dto.VisitorType;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The password was changed, and nobody was logged in.
 *
 * @param account which kind of account it was, so the page can lead to the right login
 */
public record PasswordResetResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) VisitorType account) {}
