package com.ncm.app.dto.group;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** A frequency as the User saw it. */
public record SeenGroupFrequency(@NotNull UUID id, @NotNull Long version) {}
