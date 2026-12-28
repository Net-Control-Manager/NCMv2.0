package com.ncm.app.service.login;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.exception.BusinessRuleException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The one way to get the hash of a new password, so no password skips the rules. */
@Service
@RequiredArgsConstructor
public class NewPasswordService {

  static final String TOO_SHORT = "PASSWORD_TOO_SHORT";
  static final String TOO_LONG = "PASSWORD_TOO_LONG";
  static final String LEAKED = "PASSWORD_LEAKED";

  private static final int MIN_CHARACTERS = 12;

  /** bcrypt can't use more than this. */
  private static final int MAX_BYTES = 72;

  private final PasswordEncoder passwordEncoder;
  private final CompromisedPasswordChecker leakedPasswordChecker;

  /**
   * Enforces the password rules (A2.1 AC1, AC2). Refuses to run in a transaction, because it asks
   * an external service: get the hash first, then save it.
   */
  @Transactional(propagation = Propagation.NEVER)
  public String hashNewPassword(SecretValue newPassword) {
    String password = newPassword.value();
    requireAllowedLength(password);
    if (leakedPasswordChecker.check(password).isCompromised()) {
      throw new BusinessRuleException(
          LEAKED, "This password appears in a known data leak. Choose another one.");
    }
    return passwordEncoder.encode(password);
  }

  private static void requireAllowedLength(String password) {
    if (password.codePointCount(0, password.length()) < MIN_CHARACTERS) {
      throw new BusinessRuleException(TOO_SHORT, "Use at least 12 characters.");
    }
    if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
      throw new BusinessRuleException(TOO_LONG, "This password is too long. Use a shorter one.");
    }
  }
}
