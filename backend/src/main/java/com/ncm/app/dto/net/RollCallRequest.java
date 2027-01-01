package com.ncm.app.dto.net;

import com.ncm.app.dto.RequiredLine;
import com.ncm.app.dto.StationCallsign;
import com.ncm.app.util.LongLists;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A new Roll Call, or the new content of one (spec A3.4 AC7).
 *
 * @param callsigns in the order in which they are called, each only once. May be empty
 */
public record RollCallRequest(
    @RequiredLine @Size(max = 100) String name,
    @NotNull @Size(max = MAX_CALLSIGNS) List<@StationCallsign String> callsigns) {

  private static final int MAX_CALLSIGNS = 200;

  public RollCallRequest {
    callsigns = LongLists.cutBeyond(MAX_CALLSIGNS, callsigns);
  }

  /** Masked, because it holds callsigns and free text. */
  @Override
  public String toString() {
    return "RollCallRequest[****]";
  }
}
