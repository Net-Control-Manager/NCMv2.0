package com.ncm.app.dto.group;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A new order for the frequencies of a Group (spec A3.3 AC3).
 *
 * @param frequencies all of them, as the User saw them (AC6)
 */
public record ReorderGroupFrequenciesRequest(
    @NotNull @Size(max = 50) List<@NotNull @Valid SeenGroupFrequency> frequencies) {}
