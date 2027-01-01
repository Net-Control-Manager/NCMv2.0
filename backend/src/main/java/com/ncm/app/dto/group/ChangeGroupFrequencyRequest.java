package com.ncm.app.dto.group;

import com.ncm.app.dto.PlainText;
import com.ncm.app.dto.RequiredLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * New content of a frequency (spec A3.3 AC3).
 *
 * @param bandId of a Band that the User can choose, or that the Group already uses
 * @param backupFrequency empty removes it
 * @param version of the frequency that the User changed (AC6)
 */
public record ChangeGroupFrequencyRequest(
    @NotNull UUID bandId,
    @RequiredLine @Size(max = 50) String frequency,
    @PlainText @Size(max = 50) String backupFrequency,
    @NotNull Long version) {}
