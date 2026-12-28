package com.ncm.app.dto.account;

import jakarta.validation.constraints.NotNull;

/**
 * A User's preferences (spec A2.2 AC18).
 *
 * @param isDarkMode whether Night mode is on
 */
public record ChangePreferencesRequest(@NotNull Boolean isDarkMode) {}
