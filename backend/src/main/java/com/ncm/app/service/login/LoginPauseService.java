package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.login.LoginAttemptRepository;
import com.ncm.app.exception.LoginPausedException;
import com.ncm.app.util.EmailAddresses;
import com.ncm.app.util.Sha256;
import java.time.Duration;
import java.time.Instant;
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
    countAttempt(passwordKey(kind, email, address));
  }

  /** The password was right, so earlier wrong ones no longer count (A2.1 AC14). */
  @Transactional
  public void clearPasswordAttempts(AccountKind kind, String email, String address) {
    loginAttemptRepository.deleteAttempts(passwordKey(kind, email, address));
  }

  /**
   * Enforces A2.1 AC15: 5 wrong 2FA codes pause 2FA for the whole account, from any address. Works
   * like {@link #countPasswordAttempt}, for every kind of code together.
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void countCodeAttempt(AccountName account) {
    countAttempt(codeKey(account));
  }

  /** The code was right, so earlier wrong ones no longer count (A2.1 AC15). */
  @Transactional
  public void clearCodeAttempts(AccountName account) {
    loginAttemptRepository.deleteAttempts(codeKey(account));
  }

  /** Attempts that no longer count (A2.1 AC14, AC15) aren't kept. */
  @Transactional
  public void deleteExpiredAttempts() {
    loginAttemptRepository.deleteExpiredAttempts(Instant.now());
  }

  private void countAttempt(String key) {
    Instant now = Instant.now();
    if (!loginAttemptRepository.countAttempt(key, MAX_ATTEMPTS, now, now.plus(PAUSE))) {
      throw new LoginPausedException();
    }
  }

  private static String codeKey(AccountName account) {
    return Sha256.hexOf("code " + account);
  }

  private static String passwordKey(AccountKind kind, String email, String address) {
    return Sha256.hexOf(
        String.join(" ", "password", kind.name(), address, EmailAddresses.normalize(email)));
  }
}
