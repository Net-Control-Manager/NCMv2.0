package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountName;
import java.util.function.BooleanSupplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Counts wrong 2FA codes of every kind together, for the whole account (spec A2.1 AC15). */
@Component
@RequiredArgsConstructor
public class CodeCheck {

  private final LoginPauseService loginPauseService;

  /**
   * Returns whether the code was right. Throws {@code LoginPausedException} without checking it
   * after too many wrong ones. Not in a transaction, so a refused code stays counted.
   */
  public boolean passes(AccountName account, BooleanSupplier isRightCode) {
    loginPauseService.countCodeAttempt(account);
    boolean isRight = isRightCode.getAsBoolean();
    if (isRight) {
      loginPauseService.clearCodeAttempts(account);
    }
    return isRight;
  }
}
