package com.ncm.app.dto.group;

import com.ncm.app.dto.PlainText;
import com.ncm.app.dto.RequiredLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * A frequency that a Group often uses, in the words of whoever enters it (spec A3.1 §3.1).
 *
 * @param bandId of a Band that the User can choose, or that the Group already uses
 * @param backupFrequency optional
 */
public record GroupFrequencyRequest(
    @NotNull UUID bandId,
    @RequiredLine @Size(max = 50) String frequency,
    @PlainText @Size(max = 50) String backupFrequency) {}
