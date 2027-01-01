package com.ncm.app.model.net;

import java.util.List;
import java.util.UUID;

/**
 * What a Net Template has besides its names.
 *
 * @param rollCallId optional, may be null
 * @param bandIds each only once
 */
public record NetTemplateSettings(
    UUID netTypeId, UUID rollCallId, List<UUID> bandIds, List<BandFrequency> frequencies) {}
