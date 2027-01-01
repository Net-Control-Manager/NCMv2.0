package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Where a Station is, as an Admin typed it (spec A2.7 AC16).
 *
 * @param location in any of the forms of spec A2.4 AC9
 * @param version of the Station that the Admin saw
 */
public record TypeStationLocationRequest(
    @NotBlank @Size(max = 500) String location, @NotNull Long version) {

  /** Masked, because it holds a location. */
  @Override
  public String toString() {
    return "TypeStationLocationRequest[****]";
  }
}
