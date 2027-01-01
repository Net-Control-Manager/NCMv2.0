package com.ncm.app.dto;

import jakarta.validation.constraints.Size;

/** The name of a default Group Type, Net Type or Band (spec A3.7 AC5). */
public record DefaultEntryRequest(@RequiredLine @Size(max = 50) String name) {}
