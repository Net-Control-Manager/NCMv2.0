package com.ncm.app.dto.account;

import com.ncm.app.dto.station.ClaimedStationResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * A User account, as Admins see it (spec A2.2 AC7, A2.7 AC4).
 *
 * @param phoneNumber missing if the User gave none
 */
public record UserResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
    String phoneNumber,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isSuspended,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isDeleted,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean hasAuthenticatorApp,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean usesEmailCodes,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ClaimedStationResponse> stations) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "UserResponse[****]";
  }
}
