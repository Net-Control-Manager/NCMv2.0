package com.ncm.app.service.email;

import com.ncm.app.dao.email.EmailLimitRepository;
import com.ncm.app.util.EmailAddresses;
import com.ncm.app.util.Sha256;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Limits how many emails one address gets in any 60 minutes (spec A2.2 AC25). Otherwise anyone
 * could fill a person's inbox by typing their address.
 */
@Service
@RequiredArgsConstructor
public class EmailLimitService {

  private static final Duration PERIOD = Duration.ofHours(1);

  private final EmailLimitRepository emailLimitRepository;

  /**
   * Counts an email before it is sent. Empty if the address already got the most it may: then send
   * nothing and leave earlier links and codes as they are. A refused email isn't counted, so asking
   * again doesn't make the wait longer.
   *
   * <p>Call it whether or not the address has an account, or the limit would show which have one.
   *
   * @param address or the ID of an account, for a kind that counts per account
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public Optional<CountedEmail> countEmail(LimitedEmail kind, String address) {
    String key = Sha256.hexOf(kind.name() + " " + EmailAddresses.unifySpelling(address));
    // As precise as the database, which must find the same time again.
    Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    boolean isAllowed =
        emailLimitRepository.countEmail(key, kind.getMaxPerHour(), now, now.minus(PERIOD));
    return isAllowed ? Optional.of(new CountedEmail(key, now)) : Optional.empty();
  }

  /**
   * Runs {@code email}, or a step that must succeed before it. If it fails the email no longer
   * counts, so the person can ask again (AC20).
   */
  @Transactional(propagation = Propagation.NEVER)
  public void send(CountedEmail counted, Runnable email) {
    try {
      email.run();
    } catch (RuntimeException exception) {
      takeBack(counted);
      throw exception;
    }
  }

  /** For an email that isn't sent after all. */
  @Transactional
  public void takeBack(CountedEmail counted) {
    emailLimitRepository.removeEmail(counted.limitKey(), counted.countedAt());
  }

  /** Emails that no longer count aren't kept. */
  @Transactional
  public void deleteExpiredCounts() {
    emailLimitRepository.deleteWithoutEmailsSince(Instant.now().minus(PERIOD));
  }
}
