package com.ncm.app.dto.email;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Which email templates an Admin looks for.
 *
 * @param text any part of the key, the description or the subject; empty for all
 */
public record EmailTemplateSearchRequest(@NotNull @Size(max = 254) String text) {}
