package com.ncm.app.dto.login;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** New recovery codes. They can be shown only now, because the app stores just their hashes. */
public record RecoveryCodesResponse(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> codes) {

  /** Masked, because the codes give access. */
  @Override
  public String toString() {
    return "RecoveryCodesResponse[****]";
  }
}
