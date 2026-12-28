package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.config.security.LoginFactor;
import com.ncm.app.config.security.LoginRules;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.SingleResultAuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Who may call a service method, for example {@code @PreAuthorize("@accessRules.admin()")}. Being
 * logged in is not enough: with only the password accepted, an account with 2FA may do nothing yet
 * (spec A2.1 AC13).
 */
@Component
@RequiredArgsConstructor
public class AccessRules {

  private static final Duration RECENT = Duration.ofMinutes(10);

  private final TwoFactorService twoFactorService;

  /** A2.1 AC16: a fully logged-in Admin. Every Admin needs a code. */
  public AuthorizationManager<Object> admin() {
    return LoginRules.accountWithFactor(AccountKind.ADMIN, LoginFactor.CODE.required());
  }

  /** A2.1 AC17: an Admin who entered a code in the last 10 minutes. */
  public AuthorizationManager<Object> adminWithRecentCode() {
    return LoginRules.accountWithFactor(AccountKind.ADMIN, LoginFactor.CODE.requiredWithin(RECENT));
  }

  /**
   * A2.2 AC2: an Admin who hasn't completed the setup, which is what turns on TOTP. Afterwards the
   * setup is closed, or a stolen password could replace the authenticator app.
   */
  public AuthorizationManager<Object> adminInSetup() {
    return hasTwoFactor()
        ? SingleResultAuthorizationManager.denyAll()
        : LoginRules.account(AccountKind.ADMIN);
  }

  /**
   * A User whose password was accepted, even if they still owe the code. Only for what they need to
   * enter that code.
   */
  public AuthorizationManager<Object> userWithPassword() {
    return LoginRules.account(AccountKind.USER);
  }

  /** A2.1 AC13: a fully logged-in User. Only a User with 2FA needs a code. */
  public AuthorizationManager<Object> user() {
    return hasTwoFactor()
        ? LoginRules.accountWithFactor(AccountKind.USER, LoginFactor.CODE.required())
        : LoginRules.account(AccountKind.USER);
  }

  /** A2.2 AC17: a User who entered a code, or without 2FA the password, in the last 10 minutes. */
  public AuthorizationManager<Object> userWithRecentLogin() {
    LoginFactor factor = hasTwoFactor() ? LoginFactor.CODE : LoginFactor.PASSWORD;
    return LoginRules.accountWithFactor(AccountKind.USER, factor.requiredWithin(RECENT));
  }

  /** A2.2 AC2: whether this visitor must complete the Admin setup first. */
  public boolean owesAdminSetup() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return adminInSetup().authorize(() -> authentication, this).isGranted();
  }

  /** A2.1 AC20: whether this visitor's password was accepted, but not yet the code they need. */
  public boolean owesSecondFactor() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return AccountSessions.currentAccount()
        .map(account -> account.kind() == AccountKind.ADMIN ? admin() : user())
        .filter(rule -> !rule.authorize(() -> authentication, this).isGranted())
        .isPresent();
  }

  /** Read on every call, so turning 2FA on also applies to sessions that already exist. */
  private boolean hasTwoFactor() {
    return AccountSessions.currentAccount().filter(twoFactorService::isOn).isPresent();
  }
}
