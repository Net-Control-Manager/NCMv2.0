package com.ncm.app.dto.account;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotNull;

/** A User's new password (spec A2.2 AC14). */
public record ChangePasswordRequest(@NotNull SecretValue newPassword) {}
