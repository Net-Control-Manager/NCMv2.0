package com.ncm.app.config.security;

import java.util.List;
import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;

/** A code that a logged-in account entered and that is not checked yet. */
@Getter
public class SecondFactorToken extends AbstractAuthenticationToken {

  private final String principal;
  private final SecondFactorMethod method;
  private final String credentials;

  SecondFactorToken(AccountName account, SecondFactorMethod method, String code) {
    super(List.of());
    this.principal = account.toString();
    this.method = method;
    this.credentials = code;
  }
}
