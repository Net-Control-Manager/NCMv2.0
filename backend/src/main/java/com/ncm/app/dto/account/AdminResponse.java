package com.ncm.app.dto.account;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * An Admin account, as other Admins see it (spec A2.2 AC6).
 *
 * @param firstName missing until the Admin completes the setup, like {@code lastName}
 * @param isSetupComplete false for an invited Admin who can't do anything yet
 * @param isOwner whether only this Admin can change the account, and nobody can remove it (spec
 *     A2.7 AC28)
 */
public record AdminResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
    String firstName,
    String lastName,
    String phoneNumber,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isSetupComplete,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean isOwner) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "AdminResponse[****]";
  }
}
