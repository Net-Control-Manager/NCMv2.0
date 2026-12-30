package com.ncm.app.config.security;

import java.util.List;
import org.springframework.security.authorization.AllRequiredFactorsAuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.FactorAuthorizationDecision;
import org.springframework.security.authorization.RequiredFactor;
import org.springframework.security.authorization.RequiredFactorError;

/** Builds the rules about who is logged in, from Spring Security's own checks. */
public final class LoginRules {

  private LoginRules() {}

  /** Any login of this kind of account, even one that still owes the second step. */
  public static AuthorizationManager<Object> account(AccountKind kind) {
    return AuthorityAuthorizationManager.hasRole(kind.name());
  }

  /** An Admin who acts as a User. Doesn't check whether that is over. */
  public static AuthorizationManager<Object> impersonation() {
    return AuthorityAuthorizationManager.hasAuthority(Impersonation.AUTHORITY);
  }

  /**
   * Refuses this kind of account as if it never gave the factor, even if the session has it. Other
   * visitors are refused without being asked for one.
   */
  public static AuthorizationManager<Object> accountOwingFactor(
      AccountKind kind, RequiredFactor factor) {
    AuthorizationManager<Object> accountRule = account(kind);
    AuthorizationResult factorMissing =
        new FactorAuthorizationDecision(List.of(RequiredFactorError.createMissing(factor)));
    return (authentication, object) -> {
      AuthorizationResult accountResult = accountRule.authorize(authentication, object);
      return accountResult.isGranted() ? factorMissing : accountResult;
    };
  }

  /** Checks the kind first, so only the right kind of account is asked for a factor. */
  public static AuthorizationManager<Object> accountWithFactor(
      AccountKind kind, RequiredFactor factor) {
    AuthorizationManager<Object> accountRule = account(kind);
    AuthorizationManager<Object> factorRule =
        AllRequiredFactorsAuthorizationManager.builder().requireFactor(factor).build();
    return (authentication, object) -> {
      AuthorizationResult accountResult = accountRule.authorize(authentication, object);
      return accountResult.isGranted()
          ? factorRule.authorize(authentication, object)
          : accountResult;
    };
  }
}
