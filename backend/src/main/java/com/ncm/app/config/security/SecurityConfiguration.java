package com.ncm.app.config.security;

import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.LogoutConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionFixationProtectionStrategy;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Spring Security for the whole API (spec A2.1). Services decide who may do what, with method
 * security. The URL rules here are a second line of defense for the paths of Admins, accounts and
 * Groups.
 *
 * <p>Any other path is let through on purpose: an unknown one must give 404, not 401. A build test
 * makes sure that every endpoint is protected in its service or is on the list of public ones.
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(FirstAdminSettings.class)
class SecurityConfiguration {

  private static final String ADMIN_PATHS = "/api/v1/admin/**";
  private static final String ADMIN_SETUP_PATHS = "/api/v1/admin-setup/**";
  private static final String ACCOUNT_PATHS = "/api/v1/account/**";
  private static final String GROUP_PATHS = "/api/v1/groups/**";
  static final String LOGOUT_PATH = "/api/v1/logout";

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      SecurityProblems securityProblems,
      CsrfTokenRepository csrfTokenRepository,
      SessionAuthenticationStrategy loginSessionStrategy,
      AuthenticationProvider userLoginProvider,
      AuthenticationProvider adminLoginProvider,
      AuthenticationProvider secondFactorProvider) {
    PasswordLoginFilter userLogin =
        new PasswordLoginFilter(
            PasswordLoginFilter.USER_PATH,
            userLoginProvider,
            loginSessionStrategy,
            securityProblems);
    PasswordLoginFilter adminLogin =
        new PasswordLoginFilter(
            PasswordLoginFilter.ADMIN_PATH,
            adminLoginProvider,
            loginSessionStrategy,
            securityProblems);
    return http.csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokenRepository))
        .authorizeHttpRequests(SecurityConfiguration::addUrlRules)
        .addFilterAfter(new SessionAgeLimitFilter(), SecurityContextHolderFilter.class)
        .addFilterAt(userLogin, UsernamePasswordAuthenticationFilter.class)
        .addFilterAt(adminLogin, UsernamePasswordAuthenticationFilter.class)
        .addFilterAt(
            new SecondFactorFilter(new ProviderManager(secondFactorProvider), securityProblems),
            UsernamePasswordAuthenticationFilter.class)
        .exceptionHandling(errors ->
            errors.authenticationEntryPoint(securityProblems).accessDeniedHandler(securityProblems))
        .logout(SecurityConfiguration::addLogout)
        // Remembering a refused request would start a session for every guest.
        .requestCache(RequestCacheConfigurer::disable)
        // nginx sends the other security headers, for every response.
        .headers(headers -> headers.defaultsDisabled().cacheControl(Customizer.withDefaults()))
        .build();
  }

  private static void addLogout(LogoutConfigurer<HttpSecurity> logout) {
    logout
        .logoutRequestMatcher(PathPatternRequestMatcher.pathPattern(HttpMethod.POST, LOGOUT_PATH))
        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT));
  }

  private static void addUrlRules(
      AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
          requests) {
    requests
        .requestMatchers(ADMIN_PATHS)
        .access(LoginRules.accountWithFactor(AccountKind.ADMIN, LoginFactor.CODE.required()))
        .requestMatchers(ADMIN_SETUP_PATHS)
        .access(LoginRules.account(AccountKind.ADMIN))
        .requestMatchers(ACCOUNT_PATHS, GROUP_PATHS)
        .access(
            AuthorizationManagers.anyOf(
                LoginRules.account(AccountKind.USER), LoginRules.impersonation()))
        .anyRequest()
        .permitAll();
  }

  /** The frontend reads this cookie and sends the token back in a header (ARCHITECTURE §8). */
  @Bean
  CsrfTokenRepository csrfTokenRepository() {
    CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
    repository.setCookieCustomizer(cookie -> cookie.secure(true).sameSite("Strict"));
    return repository;
  }

  /**
   * The session cookie (spec A2.1 AC4). Browsers accept a {@code __Host-} cookie only over HTTPS
   * and only from this exact host. It lives as long as a User's session; an Admin's session ends
   * earlier, on the server.
   */
  @Bean
  CookieSerializer sessionCookieSerializer() {
    DefaultCookieSerializer serializer = new DefaultCookieSerializer();
    serializer.setCookieName("__Host-NCM-SESSION");
    serializer.setCookiePath("/");
    serializer.setUseHttpOnlyCookie(true);
    serializer.setUseSecureCookie(true);
    serializer.setSameSite("Lax");
    serializer.setCookieMaxAge((int) AccountKind.USER.getIdleLimit().toSeconds());
    return serializer;
  }

  /**
   * What happens to the session at every login. The old session ends, so logging in as an Admin
   * also ends a User's session in the same browser (spec A2.2 AC4). So does the browser's sign-in
   * with a callsign (spec A2.5 AC12).
   */
  @Bean
  SessionAuthenticationStrategy loginSessionStrategy(
      CsrfTokenRepository csrfTokenRepository,
      SessionAuthenticationStrategy stationSignOutAtLogin) {
    SessionFixationProtectionStrategy newSession = new SessionFixationProtectionStrategy();
    newSession.setMigrateSessionAttributes(false);
    return new CompositeSessionAuthenticationStrategy(
        List.of(
            stationSignOutAtLogin,
            newSession,
            new IdleLimitStrategy(),
            newCsrfToken(csrfTokenRepository)));
  }

  private static CsrfAuthenticationStrategy newCsrfToken(CsrfTokenRepository csrfTokenRepository) {
    XorCsrfTokenRequestAttributeHandler writeCookieAtOnce =
        new XorCsrfTokenRequestAttributeHandler();
    writeCookieAtOnce.setCsrfRequestAttributeName(null);
    CsrfAuthenticationStrategy strategy = new CsrfAuthenticationStrategy(csrfTokenRepository);
    strategy.setRequestHandler(writeCookieAtOnce);
    return strategy;
  }
}
