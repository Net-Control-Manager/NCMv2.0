package com.ncm;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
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
    return responseTo(
            () -> {
              accountSessions.signIn(account);
              accountSessions.addCodeFactor();
            })
        .getCookie(SESSION_COOKIE);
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
