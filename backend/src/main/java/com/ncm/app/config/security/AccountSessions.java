package com.ncm.app.config.security;

import static org.springframework.session.FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.CookieSerializer.CookieValue;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** The login sessions of accounts, for services: they never touch HTTP themselves. */
@Component
@RequiredArgsConstructor
public class AccountSessions {

  private static final AuthenticationTrustResolver TRUST = new AuthenticationTrustResolverImpl();

  private final SessionAuthenticationStrategy loginSessionStrategy;
  private final FindByIndexNameSessionRepository<?> sessionRepository;
  private final CookieSerializer cookieSerializer;
  private final SecurityContextRepository securityContextRepository =
      new HttpSessionSecurityContextRepository();

  /**
   * The account that this request is logged in as, or empty for a guest. It may still owe the
   * second login step, so this never decides what someone may do: the access rules do.
   */
  public static Optional<AccountName> currentAccount() {
    return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
        .filter(TRUST::isAuthenticated)
        .map(Authentication::getName)
        .map(AccountName::parse);
  }

  /** Empty unless an Admin acts as a User. Then {@link #currentAccount} is that User. */
  public static Optional<Impersonation> currentImpersonation() {
    return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
        .flatMap(Impersonation::findIn);
  }

  /** Who really uses this browser: the Admin, also while acting as a User. */
  public static Optional<AccountName> accountInPerson() {
    return currentImpersonation().map(Impersonation::admin).or(AccountSessions::currentAccount);
  }

  /** Like {@link #currentAccount}, for services whose access rule already refused guests. */
  public static AccountName requireCurrentAccount() {
    return currentAccount().orElseThrow();
  }

  /**
   * Logs this browser in to the account of someone who just chose its password, in a new session.
   * Counts as entering that password now, so they can turn on 2FA at once (spec A2.2 AC10).
   */
  public void signIn(AccountName account) {
    Authentication authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            account.toString(),
            null,
            List.of(
                new SimpleGrantedAuthority("ROLE_" + account.kind()),
                LoginFactor.PASSWORD.grantedNow()));
    saveLogin(authentication, loginSessionStrategy);
  }

  /**
   * Counts this session as confirmed by a code, for someone who just turned on 2FA with a right
   * code. Otherwise they would have to log in again at once.
   */
  public void addCodeFactor() {
    GrantedAuthority codeFactor = LoginFactor.CODE.grantedNow();
    Authentication authentication =
        SecurityContextHolder.getContext().getAuthentication().toBuilder()
            .authorities(authorities -> {
              authorities.removeIf(
                  earlier -> codeFactor.getAuthority().equals(earlier.getAuthority()));
              authorities.add(codeFactor);
            })
            .build();
    saveLogin(authentication, new ChangeSessionIdAuthenticationStrategy());
  }

  /**
   * Sends the session cookie again, so its 30 days start over (spec A2.1 AC5). Spring Session sends
   * it only at login. Call this from one request per visit, not from every request: a slow answer
   * could otherwise put an old cookie back after a new login.
   */
  public void renewCookie() {
    HttpServletRequest request = currentRequest().getRequest();
    HttpServletResponse response = currentRequest().getResponse();
    HttpSession session = request.getSession(false);
    if (session != null) {
      cookieSerializer.writeCookieValue(new CookieValue(request, response, session.getId()));
    }
  }

  /**
   * Lets the logged-in Admin act as this User (spec A2.7 AC9). It stays the Admin's session, with
   * the age and the limits it had. It is also still found by the Admin's name, so that whatever
   * ends the Admin's sessions ends this one too.
   */
  public void startImpersonation(AccountName user) {
    Authentication adminLogin = SecurityContextHolder.getContext().getAuthentication();
    currentSession().setAttribute(PRINCIPAL_NAME_INDEX_NAME, adminLogin.getName());
    saveLogin(Impersonation.loginAs(user, adminLogin), new ChangeSessionIdAuthenticationStrategy());
  }

  /** Returns to the Admin's login as it was, so an old 2FA code stays old. */
  public void endImpersonation() {
    Authentication adminLogin = currentImpersonation().orElseThrow().adminLogin();
    saveLogin(adminLogin, new ChangeSessionIdAuthenticationStrategy());
    currentSession().removeAttribute(PRINCIPAL_NAME_INDEX_NAME);
  }

  /** Logs the account out everywhere. */
  public void endAll(AccountName account) {
    sessionRepository
        .findByPrincipalName(account.toString())
        .keySet()
        .forEach(sessionRepository::deleteById);
  }

  /**
   * Logs the account out in every other browser. Call it before {@link #addCodeFactor}: that gives
   * this session a new ID, which the database gets only at the end of the request.
   */
  public void endOthers(AccountName account) {
    String currentId = currentSession().getId();
    sessionRepository.findByPrincipalName(account.toString()).keySet().stream()
        .filter(id -> !id.equals(currentId))
        .forEach(sessionRepository::deleteById);
  }

  private void saveLogin(
      Authentication authentication, SessionAuthenticationStrategy sessionStrategy) {
    ServletRequestAttributes current = currentRequest();
    sessionStrategy.onAuthentication(authentication, current.getRequest(), current.getResponse());
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    securityContextRepository.saveContext(context, current.getRequest(), current.getResponse());
  }

  private static HttpSession currentSession() {
    return currentRequest().getRequest().getSession();
  }

  private static ServletRequestAttributes currentRequest() {
    return (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
  }
}
