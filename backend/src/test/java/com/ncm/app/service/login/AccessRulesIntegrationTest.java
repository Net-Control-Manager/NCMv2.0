package com.ncm.app.service.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.authorization.FactorAuthorizationDecision;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class AccessRulesIntegrationTest extends IntegrationTest {

  private static final Duration NOW = Duration.ZERO;
  private static final Duration ALMOST_10_MINUTES = Duration.ofMinutes(10).minusSeconds(20);
  private static final Duration TEN_MINUTES = Duration.ofMinutes(10);

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
  private final AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());

  private final ProtectedMethods protectedMethods;
  private final TotpService totpService;

  @Autowired
  AccessRulesIntegrationTest(ProtectedMethods protectedMethods, TotpService totpService) {
    this.protectedMethods = protectedMethods;
    this.totpService = totpService;
  }

  @AfterEach
  void logOut() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void AC13_anAdminNeedsACode() {
    logIn(admin, password(NOW));
    assertFactorNeeded(protectedMethods::admin);

    logIn(admin, password(NOW), code(Duration.ofHours(7)));
    assertAllowed(protectedMethods::admin);
  }

  @Test
  void AC13_aUserWith2faNeedsACode() {
    turnOnTotp(user);
    logIn(user, password(NOW));
    assertFactorNeeded(protectedMethods::user);

    logIn(user, password(NOW), code(Duration.ofDays(20)));
    assertAllowed(protectedMethods::user);
  }

  @Test
  void AC13_aUserWithout2faNeedsNoCode() {
    logIn(user, password(Duration.ofDays(20)));

    assertAllowed(protectedMethods::user);
  }

  @Test
  void AC17_changingSomethingSensitiveNeedsACodeFromTheLast10Minutes() {
    logIn(admin, password(NOW));
    assertFactorNeeded(protectedMethods::adminWithRecentCode);

    logIn(admin, password(NOW), code(ALMOST_10_MINUTES));
    assertAllowed(protectedMethods::adminWithRecentCode);

    logIn(admin, password(NOW), code(TEN_MINUTES));
    assertFactorNeeded(protectedMethods::adminWithRecentCode);
  }

  @Test
  void aUserWith2faConfirmsWithACodeAndNotWithThePassword() {
    turnOnTotp(user);

    logIn(user, password(NOW), code(TEN_MINUTES));
    assertFactorNeeded(protectedMethods::userWithRecentLogin);

    logIn(user, password(TEN_MINUTES), code(ALMOST_10_MINUTES));
    assertAllowed(protectedMethods::userWithRecentLogin);
  }

  @Test
  void aUserWithout2faConfirmsWithThePassword() {
    logIn(user, password(TEN_MINUTES));
    assertFactorNeeded(protectedMethods::userWithRecentLogin);

    logIn(user, password(ALMOST_10_MINUTES));
    assertAllowed(protectedMethods::userWithRecentLogin);
  }

  @Test
  void theOtherKindOfAccountIsRefusedWithoutAskingForACode() {
    logIn(user, password(NOW), code(NOW));
    assertForbidden(protectedMethods::admin);
    assertForbidden(protectedMethods::adminWithRecentCode);

    logIn(admin, password(NOW), code(NOW));
    assertForbidden(protectedMethods::user);
    assertForbidden(protectedMethods::userWithRecentLogin);
  }

  @Test
  void aGuestIsRefused() {
    Stream.<Runnable>of(
            protectedMethods::admin,
            protectedMethods::adminWithRecentCode,
            protectedMethods::user,
            protectedMethods::userWithRecentLogin)
        .forEach(method ->
            assertThatExceptionOfType(AuthenticationCredentialsNotFoundException.class)
                .isThrownBy(method::run));
  }

  private void turnOnTotp(AccountName account) {
    AuthenticatorApp app =
        new AuthenticatorApp(totpService.startSetup(account, "a@example.com").secret());
    totpService.confirmSetup(account, app.code());
  }

  private static void logIn(AccountName account, GrantedAuthority... factors) {
    GrantedAuthority role = new SimpleGrantedAuthority("ROLE_" + account.kind());
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                account.toString(),
                null,
                Stream.concat(Stream.of(role), Stream.of(factors)).toList()));
  }

  private static GrantedAuthority password(Duration ago) {
    return factor("PASSWORD", ago);
  }

  private static GrantedAuthority code(Duration ago) {
    return factor("CODE", ago);
  }

  private static GrantedAuthority factor(String name, Duration ago) {
    return FactorGrantedAuthority.withFactor(name).issuedAt(Instant.now().minus(ago)).build();
  }

  private static void assertAllowed(Runnable method) {
    assertThatCode(method::run).doesNotThrowAnyException();
  }

  private static void assertFactorNeeded(Runnable method) {
    assertThatExceptionOfType(AuthorizationDeniedException.class)
        .isThrownBy(method::run)
        .satisfies(denied ->
            assertThat(denied.getAuthorizationResult())
                .isInstanceOf(FactorAuthorizationDecision.class));
  }

  private static void assertForbidden(Runnable method) {
    assertThatExceptionOfType(AuthorizationDeniedException.class)
        .isThrownBy(method::run)
        .satisfies(denied ->
            assertThat(denied.getAuthorizationResult())
                .isNotInstanceOf(FactorAuthorizationDecision.class));
  }
}
