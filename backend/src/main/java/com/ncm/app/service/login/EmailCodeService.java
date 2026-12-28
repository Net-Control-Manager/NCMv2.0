package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.login.EmailCodeRepository;
import com.ncm.app.dto.SecretValue;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 2FA codes that are sent by email (spec A2.1 AC12). Doesn't check who is calling, nor whether the
 * account uses email codes: that is up to the callers.
 */
@Service
@RequiredArgsConstructor
public class EmailCodeService {

  private static final int NUMBER_OF_CODES = 1_000_000;
  private static final String SIX_DIGITS = "%06d";
  private static final int MAX_ATTEMPTS = 5;
  private static final Duration LIFETIME = Duration.ofMinutes(10);

  private final EmailCodeRepository emailCodeRepository;
  private final PasswordEncoder passwordEncoder;
  private final SecureRandom random = new SecureRandom();

  /** Stores only the hash of the new code. The account's earlier code stops working. */
  @Transactional
  public SecretValue createCode(AccountName account) {
    String code = SIX_DIGITS.formatted(random.nextInt(NUMBER_OF_CODES));
    emailCodeRepository.saveLatest(
        account.toString(), passwordEncoder.encode(code), Instant.now().plus(LIFETIME));
    return new SecretValue(code);
  }

  /**
   * Returns false if the code is wrong, used, cancelled or too old, or had 5 wrong attempts.
   * Commits on its own, so whatever the caller does next can't undo the count or the use.
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean useCode(AccountName account, String code) {
    String name = account.toString();
    Optional<String> codeHash = emailCodeRepository.countAttempt(name, MAX_ATTEMPTS, Instant.now());
    boolean isRight =
        codeHash
            .filter(hash -> passwordEncoder.matches(code.replaceAll("\\s", ""), hash))
            .isPresent();
    if (isRight) {
      emailCodeRepository.deleteCode(name);
    }
    return isRight;
  }

  /** Cancels the code that was already sent, if there is one. */
  @Transactional
  public void cancelCode(AccountName account) {
    emailCodeRepository.deleteCode(account.toString());
  }
}
