package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.dao.LoginAttemptRepository;
import com.ncm.app.exception.LoginPausedException;
import com.ncm.app.util.Sha256;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Pauses logins after too many wrong attempts (ARCHITECTURE §8). */
@Service
@RequiredArgsConstructor
public class LoginPauseService {

  private static final int MAX_ATTEMPTS = 5;
  private static final Duration PAUSE = Duration.ofMinutes(15);

  private final LoginAttemptRepository loginAttemptRepository;

  /**
   * Enforces A2.1 AC14: 5 wrong passwords pause the account for that address. Call it before the
   * password is checked; every attempt counts as wrong until {@link #clearPasswordAttempts}.
   * Commits on its own, so a failed login can't undo the count.
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void countPasswordAttempt(AccountKind kind, String email, String address) {
    Instant now = Instant.now();
    String key = passwordKey(kind, email, address);
    if (!loginAttemptRepository.countAttempt(key, MAX_ATTEMPTS, now, now.plus(PAUSE))) {
      throw new LoginPausedException();
    }
  }

  /** The password was right, so earlier wrong ones no longer count (A2.1 AC14). */
  @Transactional
  public void clearPasswordAttempts(AccountKind kind, String email, String address) {
    loginAttemptRepository.deleteAttempts(passwordKey(kind, email, address));
  }

  /** Attempts that no longer count (A2.1 AC14) aren't kept. */
  @Transactional
  public void deleteExpiredAttempts() {
    loginAttemptRepository.deleteExpiredAttempts(Instant.now());
  }

  private static String passwordKey(AccountKind kind, String email, String address) {
    return Sha256.hexOf(
        String.join(" ", "password", kind.name(), address, email.strip().toLowerCase(Locale.ROOT)));
  }
}
