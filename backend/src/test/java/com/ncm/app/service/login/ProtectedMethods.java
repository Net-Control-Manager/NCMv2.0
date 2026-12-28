package com.ncm.app.service.login;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

/** Uses {@link AccessRules} the way services do. */
@Component
public class ProtectedMethods {

  @PreAuthorize("@accessRules.admin()")
  public void admin() {}

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void adminWithRecentCode() {}

  @PreAuthorize("@accessRules.user()")
  public void user() {}

  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void userWithRecentLogin() {}
}
