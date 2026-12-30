package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.config.security.LoginFactor;
import com.ncm.app.config.security.LoginRules;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.RequiredFactor;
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
  private final BlockedAccountService blockedAccountService;

  /** A2.1 AC16: a fully logged-in Admin. Every Admin needs a code. */
  public AuthorizationManager<Object> admin() {
    return unlessBlocked(
        LoginRules.accountWithFactor(AccountKind.ADMIN, LoginFactor.CODE.required()));
  }

  /** A2.1 AC17: an Admin who entered a code in the last 10 minutes. */
  public AuthorizationManager<Object> adminWithRecentCode() {
    return unlessBlocked(
        LoginRules.accountWithFactor(AccountKind.ADMIN, LoginFactor.CODE.requiredWithin(RECENT)));
  }

  /**
   * A2.2 AC2: an Admin who hasn't completed the setup, which is what turns on TOTP. Afterwards the
   * setup is closed, or a stolen password could replace the authenticator app.
   */
  public AuthorizationManager<Object> adminInSetup() {
    return hasTwoFactor()
        ? SingleResultAuthorizationManager.denyAll()
        : unlessBlocked(LoginRules.account(AccountKind.ADMIN));
  }

  /**
   * A User whose password was accepted, even if they still owe the code. Only for what they need to
   * enter that code.
   */
  public AuthorizationManager<Object> userWithPassword() {
    return unlessBlocked(LoginRules.account(AccountKind.USER));
  }

  /**
   * Like {@link #userInPerson}, and also an Admin who acts as this User. So a change behind this
   * rule must be recorded with {@code AdminActionService.recordIfImpersonated} (spec A2.7 AC12).
   */
  public AuthorizationManager<Object> user() {
    if (AccountSessions.currentImpersonation().isEmpty()) {
      return userInPerson();
    }
    return isImpersonationOver()
        ? SingleResultAuthorizationManager.denyAll()
        : LoginRules.impersonation();
  }

  /** Spec A2.7 AC10: an Admin who acts as a User, also when the time is over. */
  public AuthorizationManager<Object> impersonating() {
    return LoginRules.impersonation();
  }

  /**
   * A2.1 AC13: a fully logged-in User, never an Admin who acts as them. Only a User with 2FA needs
   * a code.
   */
  public AuthorizationManager<Object> userInPerson() {
    return hasTwoFactor()
        ? userWithFactor(LoginFactor.CODE.required())
        : unlessBlocked(LoginRules.account(AccountKind.USER));
  }

  /**
   * A2.2 AC17: a User in person who entered a code, or without 2FA the password, in the last 10
   * minutes.
   */
  public AuthorizationManager<Object> userWithRecentLogin() {
    LoginFactor factor = hasTwoFactor() ? LoginFactor.CODE : LoginFactor.PASSWORD;
    return userWithFactor(factor.requiredWithin(RECENT));
  }

  /**
   * Spec A2.7 AC10, AC13: whether an Admin acts as a User, but the time is over or one of the two
   * accounts is blocked.
   */
  public boolean isImpersonationOver() {
    return AccountSessions.currentImpersonation()
        .filter(impersonation ->
            !impersonation.timeLeft().isPositive()
                || blockedAccountService.isBlocked(impersonation.admin())
                || blockedAccountService.isBlocked(AccountSessions.requireCurrentAccount()))
        .isPresent();
  }

  /** A2.2 AC2: whether this visitor must complete the Admin setup first. */
  public boolean owesAdminSetup() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return adminInSetup().authorize(() -> authentication, this).isGranted();
  }

  /** Whether this visitor passes {@link #user}, for services that also serve other visitors. */
  public boolean isUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return user().authorize(() -> authentication, this).isGranted();
  }

  /** A2.1 AC20: whether this visitor's password was accepted, but not yet the code they need. */
  public boolean owesSecondFactor() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return AccountSessions.currentAccount()
        .map(account -> account.kind() == AccountKind.ADMIN ? admin() : user())
        .filter(rule -> !rule.authorize(() -> authentication, this).isGranted())
        .isPresent();
  }

  /**
   * After a password reset, a code that a session already has doesn't count until the User logs in
   * with their app (A2.2 AC24). The reset ends all sessions, but a login with an emailed code at
   * that same moment could still start a new one.
   */
  private AuthorizationManager<Object> userWithFactor(RequiredFactor factor) {
    return unlessBlocked(
        AccountSessions.currentAccount().filter(twoFactorService::mustUseApp).isPresent()
            ? LoginRules.accountOwingFactor(AccountKind.USER, factor)
            : LoginRules.accountWithFactor(AccountKind.USER, factor));
  }

  /**
   * Removing or suspending an account ends its sessions. A login at that same moment could still
   * start a new one, so the account itself is checked on every call too.
   */
  private AuthorizationManager<Object> unlessBlocked(AuthorizationManager<Object> rule) {
    return AccountSessions.currentAccount().filter(blockedAccountService::isBlocked).isPresent()
        ? SingleResultAuthorizationManager.denyAll()
        : rule;
  }

  /** Read on every call, so turning 2FA on also applies to sessions that already exist. */
  private boolean hasTwoFactor() {
    return AccountSessions.currentAccount().filter(twoFactorService::isOn).isPresent();
  }
}
