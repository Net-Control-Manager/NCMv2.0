package com.ncm.app.dto.login;

import java.util.List;

/** New recovery codes. They can be shown only now, because the app stores just their hashes. */
public record RecoveryCodesResponse(List<String> codes) {

  /** Masked, because the codes give access. */
  @Override
  public String toString() {
    return "RecoveryCodesResponse[****]";
  }
}
