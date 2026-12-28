package com.ncm.app.config.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/** The first login step. Takes the form fields {@code email} and {@code password}, answers 204. */
class PasswordLoginFilter extends UsernamePasswordAuthenticationFilter {

  static final String ADMIN_PATH = "/api/v1/admin/login";

  PasswordLoginFilter(
      String path,
      AuthenticationManager authenticationManager,
      SessionAuthenticationStrategy loginSessionStrategy,
      AuthenticationFailureHandler failureHandler) {
    super(authenticationManager);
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
