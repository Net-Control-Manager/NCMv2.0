package com.ncm.app.dto.group;

import com.ncm.app.util.Texts;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Who should also manage a Group: either a callsign that a User has claimed, or an email address
 * (spec A3.2 AC9, AC10). 254 characters is the longest address.
 */
public record InviteManagerRequest(
    @Size(max = 100) String callsign, @Email @Size(max = 254) String email) {

  @Schema(hidden = true)
  @AssertTrue(message = "must have either a callsign or an email address")
  public boolean isEitherCallsignOrEmail() {
    return (Texts.stripToNull(callsign) == null) != (Texts.stripToNull(email) == null);
  }

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "InviteManagerRequest[****]";
  }
}
