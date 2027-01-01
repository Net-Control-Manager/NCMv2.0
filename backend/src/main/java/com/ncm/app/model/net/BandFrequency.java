package com.ncm.app.model.net;

import jakarta.persistence.Embeddable;
import java.util.UUID;

/**
 * A frequency on a Band, in the words of whoever entered it (spec A3.1 §3.1).
 *
 * @param backupFrequency optional, may be null
 */
@Embeddable
public record BandFrequency(UUID bandId, String frequency, String backupFrequency) {}
