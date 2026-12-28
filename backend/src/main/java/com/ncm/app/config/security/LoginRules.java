package com.ncm.app.config.security;

import org.springframework.security.authorization.AllRequiredFactorsAuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.RequiredFactor;

/** Builds the rules about who is logged in, from Spring Security's own checks. */
public final class LoginRules {

  private LoginRules() {}

  /** Any login of this kind of account, even one that still owes the second step. */
  public static AuthorizationManager<Object> account(AccountKind kind) {
    return AuthorityAuthorizationManager.hasRole(kind.name());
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
