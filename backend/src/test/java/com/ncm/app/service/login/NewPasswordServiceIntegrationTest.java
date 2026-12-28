package com.ncm.app.service.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;

class NewPasswordServiceIntegrationTest extends IntegrationTest {

  private static final String PASSWORD = "a long enough password";

  private final NewPasswordService newPasswordService;
  private final PasswordEncoder passwordEncoder;

  @Autowired
  NewPasswordServiceIntegrationTest(
      NewPasswordService newPasswordService, PasswordEncoder passwordEncoder) {
    this.newPasswordService = newPasswordService;
    this.passwordEncoder = passwordEncoder;
  }

  @Test
  void AC1_returnsASaltedHashFromTheDelegatingEncoder() {
    String hash = hash(PASSWORD);

    assertThat(hash).startsWith("{bcrypt}").doesNotContain(PASSWORD).isNotEqualTo(hash(PASSWORD));
    assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
    assertThat(passwordEncoder.matches(PASSWORD + "x", hash)).isFalse();
  }

  @Test
  void AC2_refusesAPasswordUnder12Characters() {
    assertRefused("x".repeat(11), "PASSWORD_TOO_SHORT");
    assertThat(hash("x".repeat(12))).isNotEmpty();
  }

  /** An emoji is two Java chars but one character to the person who types it. */
  @Test
  void AC2_countsAnEmojiAsOneCharacter() {
    assertRefused("\uD83D\uDE00".repeat(11), "PASSWORD_TOO_SHORT");
  }

  @Test
  void AC2_refusesAPasswordOver72Bytes() {
    assertRefused("x".repeat(73), "PASSWORD_TOO_LONG");
    assertRefused("\u00E9".repeat(37), "PASSWORD_TOO_LONG");
    assertThat(hash("x".repeat(72))).isNotEmpty();
  }

  @Test
  void AC2_refusesALeakedPassword() {
    assertRefused(LeakedPasswordStub.LEAKED_PASSWORD, "PASSWORD_LEAKED");
  }

  @Test
  void AC21_springsOwnLogLineAboutTheLeakCheckIsOff() {
    assertThat(LoggerFactory.getLogger(HaveIBeenPwnedRestApiPasswordChecker.class).isErrorEnabled())
        .isFalse();
  }

  private String hash(String password) {
    return newPasswordService.hashNewPassword(new SecretValue(password));
  }

  private void assertRefused(String password, String code) {
    assertThatExceptionOfType(BusinessRuleException.class)
        .isThrownBy(() -> hash(password))
        .returns(code, BusinessRuleException::getCode);
  }
}
