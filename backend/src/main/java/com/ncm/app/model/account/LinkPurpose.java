package com.ncm.app.model.account;

import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What a one-use link is for, how long it works, and which page it opens (spec A2.2 §3.2). */
@Getter
@RequiredArgsConstructor
public enum LinkPurpose {
  SIGN_UP(Duration.ofHours(24), "/signup/confirm"),
  PASSWORD_RESET(Duration.ofMinutes(15), "/password-reset/confirm"),
  EMAIL_CHANGE(Duration.ofHours(24), "/account/confirm-email"),
  ADMIN_INVITATION(Duration.ofHours(24), "/admin/invitation"),
  ADMIN_EMAIL_CHANGE(Duration.ofHours(24), "/admin/confirm-email");

  private final Duration lifetime;
  private final String page;
}
