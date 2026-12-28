package com.ncm.app.config.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;

/** Gives a new session the idle limit of the account that logs in (spec A2.1 AC5). */
class IdleLimitStrategy implements SessionAuthenticationStrategy {

  @Override
  public void onAuthentication(
      Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
    AccountKind kind = AccountName.parse(authentication.getName()).kind();
    request.getSession().setMaxInactiveInterval((int) kind.getIdleLimit().toSeconds());
  }
}
