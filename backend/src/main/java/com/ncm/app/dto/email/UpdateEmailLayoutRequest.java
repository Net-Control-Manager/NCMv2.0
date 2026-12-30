package com.ncm.app.dto.email;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** New layout. {@code version} is the version the Admin edited (optimistic locking). */
public record UpdateEmailLayoutRequest(
    @NotBlank @Size(max = 100_000) String htmlLayout,
    @NotBlank @Size(max = 100_000) String textLayout,
    long version) {}
