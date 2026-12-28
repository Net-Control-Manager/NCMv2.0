package com.ncm.app.config.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Spring Security for the whole API (spec A2.1). Services decide who may do what, with method
 * security. The URL rules here are a second line of defense for the Admin paths.
 *
 * <p>Any other path is let through on purpose: an unknown one must give 404, not 401. A build test
 * makes sure that every endpoint is protected in its service or is on the list of public ones.
 */
@Configuration
@EnableMethodSecurity
class SecurityConfiguration {

  private static final String ADMIN_PATHS = "/api/v1/admin/**";
  private static final String LOGOUT_PATH = "/api/v1/logout";

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      SecurityProblems securityProblems,
      CsrfTokenRepository csrfTokenRepository) {
    return http.csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokenRepository))
        .authorizeHttpRequests(requests ->
            requests.requestMatchers(ADMIN_PATHS).hasRole("ADMIN").anyRequest().permitAll())
        .exceptionHandling(errors ->
            errors.authenticationEntryPoint(securityProblems).accessDeniedHandler(securityProblems))
        .logout(logout ->
            logout
                .logoutRequestMatcher(
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, LOGOUT_PATH))
                .logoutSuccessHandler(
                    new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
        // Remembering a refused request would start a session for every guest.
        .requestCache(RequestCacheConfigurer::disable)
        // nginx sends the other security headers, for every response.
        .headers(headers -> headers.defaultsDisabled().cacheControl(Customizer.withDefaults()))
        .build();
  }

  /** The frontend reads this cookie and sends the token back in a header (ARCHITECTURE §8). */
  @Bean
  CsrfTokenRepository csrfTokenRepository() {
    CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
    repository.setCookieCustomizer(cookie -> cookie.secure(true).sameSite("Strict"));
    return repository;
  }
}
