package com.ncm.app.config.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/** The first login step. Takes the form fields {@code email} and {@code password}, answers 204. */
class PasswordLoginFilter extends UsernamePasswordAuthenticationFilter {

  static final String USER_PATH = "/api/v1/login";
  static final String ADMIN_PATH = "/api/v1/admin/login";

  /** Without a ProviderManager, which would add the internet address to the stored login. */
  PasswordLoginFilter(
      String path,
      AuthenticationProvider loginProvider,
      SessionAuthenticationStrategy loginSessionStrategy,
      AuthenticationFailureHandler failureHandler) {
    super(loginProvider::authenticate);
    setRequiresAuthenticationRequestMatcher(
        PathPatternRequestMatcher.pathPattern(HttpMethod.POST, path));
    setUsernameParameter("email");
    // The login pause counts per internet address (spec A2.1 AC14).
    setAuthenticationDetailsSource(HttpServletRequest::getRemoteAddr);
    setSessionAuthenticationStrategy(loginSessionStrategy);
    setSecurityContextRepository(new HttpSessionSecurityContextRepository());
    setAuthenticationSuccessHandler(
        (request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value()));
    setAuthenticationFailureHandler(failureHandler);
  }
}
