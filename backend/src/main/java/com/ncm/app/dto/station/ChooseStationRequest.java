package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotNull;

/** Which of their Stations the User acts as (spec A2.5 AC10). */
public record ChooseStationRequest(@NotNull Long stationId) {}
