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

  /** Returns the session cookie, to send with later requests. */
  public Cookie signIn(AccountName account) throws Exception {
    return responseToSignIn(account).getCookie(SESSION_COOKIE);
  }

  public MockHttpServletResponse responseToSignIn(AccountName account, Cookie... cookies)
      throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setCookies(cookies);
    MockHttpServletResponse response = new MockHttpServletResponse();
    sessionRepositoryFilter.doFilter(
        request,
        response,
        (wrappedRequest, wrappedResponse) ->
            signInDuring(
                account,
                (HttpServletRequest) wrappedRequest,
                (HttpServletResponse) wrappedResponse));
    return response;
  }

  private void signInDuring(
      AccountName account, HttpServletRequest request, HttpServletResponse response) {
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    try {
      accountSessions.signIn(account);
    } finally {
      RequestContextHolder.resetRequestAttributes();
      SecurityContextHolder.clearContext();
    }
  }
}
