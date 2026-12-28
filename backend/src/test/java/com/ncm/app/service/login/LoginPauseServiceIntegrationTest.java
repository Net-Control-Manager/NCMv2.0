package com.ncm.app.service.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.ncm.IntegrationTest;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.exception.LoginPausedException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

class LoginPauseServiceIntegrationTest extends IntegrationTest {

  private static final String ADDRESS = "192.0.2.1";

  private final String email = UUID.randomUUID() + "@example.com";

  private final LoginPauseService loginPauseService;
  private final TransactionTemplate transactionTemplate;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  LoginPauseServiceIntegrationTest(
      LoginPauseService loginPauseService,
      TransactionTemplate transactionTemplate,
      JdbcTemplate jdbcTemplate) {
    this.loginPauseService = loginPauseService;
    this.transactionTemplate = transactionTemplate;
    this.jdbcTemplate = jdbcTemplate;
  }

  /** Expiry times are moved for every row, so each test starts without any. */
  @BeforeEach
  void deleteAttempts() {
    jdbcTemplate.update("DELETE FROM login_attempt");
  }

  @Test
  void AC14_theSixthAttemptIsRefused() {
    countAttempts(5);

    assertPaused();
  }

  @Test
  void AC14_anotherAddressOrKindOfAccountStillWorks() {
    countAttempts(5);

    assertThatCode(() -> attempt(AccountKind.USER, email, "192.0.2.2")).doesNotThrowAnyException();
    assertThatCode(() -> attempt(AccountKind.ADMIN, email, ADDRESS)).doesNotThrowAnyException();
  }

  @Test
  void AC14_writingTheEmailDifferentlyDoesNotHelp() {
    countAttempts(5);

    assertThatExceptionOfType(LoginPausedException.class)
        .isThrownBy(() -> attempt(AccountKind.USER, " " + email.toUpperCase(), ADDRESS));
  }

  @Test
  void AC14_thePauseEndsAfter15Minutes() {
    countAttempts(5);

    pass(Duration.ofMinutes(14));
    assertPaused();
    pass(Duration.ofMinutes(1));
    countAttempts(5);
    assertPaused();
  }

  @Test
  void AC14_theRightPasswordClearsEarlierWrongOnes() {
    countAttempts(4);

    loginPauseService.clearPasswordAttempts(AccountKind.USER, email, ADDRESS);

    countAttempts(5);
    assertPaused();
  }

  @Test
  void AC14_guessesSentAtTheSameTimeAreAllCounted() {
    AtomicInteger accepted = new AtomicInteger();

    IntStream.range(0, 40)
        .parallel()
        .forEach(ignored -> {
          try {
            countAttempts(1);
            accepted.incrementAndGet();
          } catch (LoginPausedException expected) {
            // Only the first five may pass.
          }
        });

    assertThat(accepted).hasValue(5);
  }

  @Test
  void AC14_aFailedLoginDoesNotUndoTheCount() {
    transactionTemplate.executeWithoutResult(transaction -> {
      countAttempts(5);
      transaction.setRollbackOnly();
    });

    assertPaused();
  }

  @Test
  void storesNeitherTheEmailNorTheAddress() {
    countAttempts(1);

    assertThat(jdbcTemplate.queryForObject("SELECT attempt_key FROM login_attempt", String.class))
        .matches("[0-9a-f]{64}");
  }

  @Test
  void deletesOnlyAttemptsThatNoLongerCount() {
    countAttempts(1);
    pass(Duration.ofMinutes(15));
    attempt(AccountKind.ADMIN, email, ADDRESS);

    loginPauseService.deleteExpiredAttempts();

    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM login_attempt", Integer.class))
        .isEqualTo(1);
  }

  private void countAttempts(int number) {
    for (int i = 0; i < number; i++) {
      attempt(AccountKind.USER, email, ADDRESS);
    }
  }

  private void attempt(AccountKind kind, String emailAsTyped, String address) {
    loginPauseService.countPasswordAttempt(kind, emailAsTyped, address);
  }

  private void assertPaused() {
    assertThatExceptionOfType(LoginPausedException.class).isThrownBy(() -> countAttempts(1));
  }

  private void pass(Duration time) {
    jdbcTemplate.update(
        "UPDATE login_attempt SET expires_at = expires_at - make_interval(secs => ?)",
        time.toSeconds());
  }
}
