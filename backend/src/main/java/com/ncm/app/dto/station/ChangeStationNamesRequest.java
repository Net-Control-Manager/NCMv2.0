package com.ncm.app.dto.station;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The names to show instead of the ones on the FCC license (spec A2.7 AC14). A missing or empty one
 * brings the FCC's back.
 *
 * @param version of the Station that the Admin saw
 */
public record ChangeStationNamesRequest(
    @Size(max = 100) String changedFirstName,
    @Size(max = 100) String changedLastName,
    @NotNull Long version) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ChangeStationNamesRequest[****]";
  }
}
