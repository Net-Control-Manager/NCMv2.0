package com.ncm;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.session.web.http.SessionRepositoryFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Logs a test browser in to any account, through the app's real session storage. */
@Component
@RequiredArgsConstructor
public class TestLogin {

  public static final String SESSION_COOKIE = "__Host-NCM-SESSION";

  private final SessionRepositoryFilter<?> sessionRepositoryFilter;
  private final AccountSessions accountSessions;

  /**
   * Returns the session cookie, to send with later requests. An account with 2FA still owes the
   * second login step.
   */
  public Cookie signIn(AccountName account) throws Exception {
    return responseToSignIn(account).getCookie(SESSION_COOKIE);
  }

  /** Like {@link #signIn}, with the second login step done just now. */
  public Cookie signInWithCode(AccountName account) throws Exception {
    return responseToSignInWithCode(account, () -> {}).getCookie(SESSION_COOKIE);
  }

  /** Runs something as this account, fully logged in just now. Afterwards nobody is logged in. */
  public void runWithCode(AccountName account, Runnable action) throws Exception {
    responseToSignInWithCode(account, action);
  }

  /** For a service that asks only who is logged in, not what they may do. Has no session. */
  public static <T> T callAs(AccountName account, Supplier<T> action) {
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(account.toString(), null, List.of()));
    try {
      return action.get();
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  /** Like {@link #runWithCode}, but the account still owes the second login step. */
  public void runWithoutCode(AccountName account, Runnable action) throws Exception {
    responseTo(() -> {
      accountSessions.signIn(account);
      action.run();
    });
  }

  /** Like {@link #signInWithCode}, but the code was entered this long ago. */
  public Cookie signInWithOldCode(AccountName account, Duration age) throws Exception {
    return responseToSignInWithCode(account, () -> ageAuthority("FACTOR_CODE", age))
        .getCookie(SESSION_COOKIE);
  }

  /** Like {@link #signIn}, but the password was entered this long ago. */
  public Cookie signInWithOldPassword(AccountName account, Duration age) throws Exception {
    return responseTo(
            () -> {
              accountSessions.signIn(account);
              ageAuthority("FACTOR_PASSWORD", age);
            })
        .getCookie(SESSION_COOKIE);
  }

  /**
   * An Admin who has acted as this User for some time.
   *
   * @param codeAge how long ago the Admin entered their code
   */
  public Cookie impersonate(AccountName admin, AccountName user, Duration codeAge, Duration time)
      throws Exception {
    return responseToSignInWithCode(
            admin,
            () -> {
              ageAuthority("FACTOR_CODE", codeAge);
              accountSessions.startImpersonation(user);
              ageAuthority("IMPERSONATION_START", time);
            })
        .getCookie(SESSION_COOKIE);
  }

  private MockHttpServletResponse responseToSignInWithCode(AccountName account, Runnable next)
      throws Exception {
    return responseTo(() -> {
      accountSessions.signIn(account);
      accountSessions.addCodeFactor();
      next.run();
    });
  }

  /** The stored session holds this same context object, and is saved at the end of the request. */
  private static void ageAuthority(String name, Duration age) {
    SecurityContext context = SecurityContextHolder.getContext();
    GrantedAuthority oldFactor =
        FactorGrantedAuthority.withAuthority(name).issuedAt(Instant.now().minus(age)).build();
    context.setAuthentication(
        context.getAuthentication().toBuilder()
            .authorities(authorities -> {
              authorities.removeIf(
                  factor -> oldFactor.getAuthority().equals(factor.getAuthority()));
              authorities.add(oldFactor);
            })
            .build());
  }

  public MockHttpServletResponse responseToSignIn(AccountName account, Cookie... cookies)
      throws Exception {
    return responseTo(() -> accountSessions.signIn(account), cookies);
  }

  private MockHttpServletResponse responseTo(Runnable login, Cookie... cookies) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setCookies(cookies);
    MockHttpServletResponse response = new MockHttpServletResponse();
    sessionRepositoryFilter.doFilter(
        request,
        response,
        (wrappedRequest, wrappedResponse) ->
            runDuring(
                login, (HttpServletRequest) wrappedRequest, (HttpServletResponse) wrappedResponse));
    return response;
  }

  private static void runDuring(
      Runnable login, HttpServletRequest request, HttpServletResponse response) {
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    try {
      login.run();
    } finally {
      RequestContextHolder.resetRequestAttributes();
      SecurityContextHolder.clearContext();
    }
  }
}
