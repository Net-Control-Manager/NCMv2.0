package com.ncm.app.dto.net;

import com.ncm.app.dto.ChosenOrTypedRequest;
import com.ncm.app.dto.DefaultNetName;
import com.ncm.app.dto.RequiredLine;
import com.ncm.app.util.LongLists;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * A new Net Template, or the new content of one (spec A3.4).
 *
 * @param defaultNetName may hold the variables of AC3
 * @param bands in this order, may be empty. The same one twice counts once
 * @param frequencies in this order, may be empty. The first one is the primary frequency (AC5)
 * @param rollCallId optional, of a Roll Call of the same Group (AC6, AC9)
 */
public record NetTemplateRequest(
    @RequiredLine @Size(max = 100) String name,
    @RequiredLine @DefaultNetName @Size(max = 200) String defaultNetName,
    @NotNull @Valid ChosenOrTypedRequest netType,
    @NotNull @Size(max = MAX_ENTRIES) List<@NotNull @Valid ChosenOrTypedRequest> bands,
    @NotNull @Size(max = MAX_ENTRIES) List<@NotNull @Valid NetTemplateFrequencyRequest> frequencies,
    UUID rollCallId) {

  private static final int MAX_ENTRIES = 50;

  public NetTemplateRequest {
    bands = LongLists.cutBeyond(MAX_ENTRIES, bands);
    frequencies = LongLists.cutBeyond(MAX_ENTRIES, frequencies);
  }

  /** Masked, because it holds free text. */
  @Override
  public String toString() {
    return "NetTemplateRequest[****]";
  }
}
