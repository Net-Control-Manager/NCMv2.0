package com.ncm.app.dto.login;

import com.ncm.app.dto.SecretValue;
import jakarta.validation.constraints.NotNull;

/** The first right code, which turns on a kind of 2FA (spec A2.2 AC12). */
public record TwoFactorCodeRequest(@NotNull SecretValue code) {}
