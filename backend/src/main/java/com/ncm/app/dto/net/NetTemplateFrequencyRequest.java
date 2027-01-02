package com.ncm.app.dto.net;

import com.ncm.app.dto.ChosenOrTypedRequest;
import com.ncm.app.dto.PlainText;
import com.ncm.app.dto.RequiredLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A frequency of a Net Template, in the words of whoever enters it (spec A3.4 AC5).
 *
 * @param band doesn't have to be one of the Net Template's Bands
 * @param backupFrequency optional
 */
public record NetTemplateFrequencyRequest(
    @NotNull @Valid ChosenOrTypedRequest band,
    @RequiredLine @Size(max = 50) String frequency,
    @PlainText @Size(max = 50) String backupFrequency) {}
