package com.ncm.app.dto.station;

import com.ncm.app.dto.ValidPhoneNumber;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Everything a User can change on their own Station (spec A2.6 AC5). Whatever is missing or empty
 * is removed.
 *
 * @param changedFirstName empty to show the one on the FCC license again (AC7)
 * @param credentials EmComm certifications, in the User's own words
 * @param version of the Station that the User changed (AC8)
 */
public record ChangeStationDetailsRequest(
    @Size(max = 100) String changedFirstName,
    @Size(max = 100) String changedLastName,
    @Size(max = 100) String district,
    @Email @Size(max = 254) String email,
    @ValidPhoneNumber String phoneNumber,
    @Size(max = 500) String credentials,
    @NotNull Long version) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "ChangeStationDetailsRequest[****]";
  }
}
