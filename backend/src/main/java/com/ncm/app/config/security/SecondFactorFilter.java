package com.ncm.app.config.security;

import com.ncm.app.exception.WrongCodeException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.Objects;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * The second login step, also used to confirm a sensitive action with a new code (spec A2.1 AC13,
 * AC17). Takes the form fields {@code method} and {@code code}, and answers 204.
 */
class SecondFactorFilter extends AbstractAuthenticationProcessingFilter {

  static final String PATH = "/api/v1/login/second-factor";

  SecondFactorFilter(
      AuthenticationManager authenticationManager, AuthenticationFailureHandler failureHandler) {
    super(PathPatternRequestMatcher.pathPattern(HttpMethod.POST, PATH), authenticationManager);
    // Adds the code factor to what the session already has.
    setMfaEnabled(true);
    // Not a new session: that would restart the 8 hours of an Admin's session (AC5).
    setSessionAuthenticationStrategy(new ChangeSessionIdAuthenticationStrategy());
    setSecurityContextRepository(new HttpSessionSecurityContextRepository());
    setAuthenticationSuccessHandler(
        (request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value()));
    setAuthenticationFailureHandler(failureHandler);
  }

  @Override
  public Authentication attemptAuthentication(
      HttpServletRequest request, HttpServletResponse response) {
    AccountName account =
        AccountSessions.currentAccount()
            // An Admin who acts as a User must not get further with the User's code.
            .filter(user -> AccountSessions.currentImpersonation().isEmpty())
            .orElseThrow(() -> new InsufficientAuthenticationException("No password login yet"));
    String code = Objects.requireNonNullElse(request.getParameter("code"), "");
    return getAuthenticationManager()
        .authenticate(new SecondFactorToken(account, requestedMethod(request), code));
  }

  private static SecondFactorMethod requestedMethod(HttpServletRequest request) {
    String name = request.getParameter("method");
    return Arrays.stream(SecondFactorMethod.values())
        .filter(method -> method.name().equals(name))
        .findFirst()
        .orElseThrow(WrongCodeException::new);
  }
}
