package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.login.LoginAttemptRepository;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.util.Sha256;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Pauses a User's claims after too many wrong addresses (spec A2.5 AC4). */
@Service
@RequiredArgsConstructor
class ClaimPauseService {

  private static final int MAX_ATTEMPTS = 5;
  private static final Duration PAUSE = Duration.ofHours(1);

  private final LoginAttemptRepository loginAttemptRepository;

  /**
   * Call it before the address is checked, so that attempts at the same moment all count. Every
   * attempt counts as failed until {@link #takeBackAttempt}.
   */
  @Transactional
  public void countAttempt(AccountName user) {
    Instant now = Instant.now();
    if (!loginAttemptRepository.countAttempt(key(user), MAX_ATTEMPTS, now, now.plus(PAUSE))) {
      throw new BusinessRuleException(
          "CLAIM_PAUSED", "Too many failed attempts. Please try again in an hour.");
    }
  }

  /**
   * The address was right. Earlier failed attempts still count: otherwise someone could guess
   * without end, by giving one address they know after every four guesses.
   */
  @Transactional
  public void takeBackAttempt(AccountName user) {
    loginAttemptRepository.takeBackAttempt(key(user));
  }

  private static String key(AccountName user) {
    return Sha256.hexOf("claim " + user);
  }
}
