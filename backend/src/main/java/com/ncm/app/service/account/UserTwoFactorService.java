package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.dto.login.TotpSetupResponse;
import com.ncm.app.dto.login.TwoFactorCodeRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.email.CountedEmail;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import com.ncm.app.service.login.CodeCheck;
import com.ncm.app.service.login.EmailCodeService;
import com.ncm.app.service.login.TotpService;
import com.ncm.app.service.login.TwoFactorService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * How a User turns 2FA on and off, and gets codes by email (spec A2.2 AC12). Without transactions
 * of its own, because emails are sent after the code is saved (decision 0003).
 */
@Service
@RequiredArgsConstructor
public class UserTwoFactorService {

  static final String EMAIL_CODES_OFF = "EMAIL_CODES_OFF";
  static final String EMAIL_CODES_BLOCKED = "EMAIL_CODES_BLOCKED";
  static final String TOO_MANY_EMAIL_CODES = "TOO_MANY_EMAIL_CODES";

  private final UserAccountService userAccountService;
  private final AccountEmailService accountEmailService;
  private final TwoFactorService twoFactorService;
  private final TotpService totpService;
  private final EmailCodeService emailCodeService;
  private final CodeCheck codeCheck;
  private final EmailLimitService emailLimitService;
  private final AccountSessions accountSessions;

  /** For the second login step, and to confirm a sensitive action later. */
  @PreAuthorize("@accessRules.userWithPassword()")
  public void sendLoginCode() {
    AccountName user = AccountSessions.requireCurrentAccount();
    if (!twoFactorService.usesEmailCodes(user)) {
      throw new BusinessRuleException(EMAIL_CODES_OFF, "This account doesn't use email codes.");
    }
    if (!twoFactorService.acceptsEmailCodes(user)) {
      throw new BusinessRuleException(
          EMAIL_CODES_BLOCKED,
          "Your password was reset by email. Log in with your authenticator app or a recovery code.");
    }
    sendCode(user);
  }

  /** Can be repeated: only the latest secret works. An earlier app works until the new one does. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public TotpSetupResponse startTotp() {
    AccountName user = AccountSessions.requireCurrentAccount();
    return totpService.startSetup(user, userAccountService.getEmail(user));
  }

  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public RecoveryCodesResponse turnOnTotp(TwoFactorCodeRequest request) {
    RecoveryCodesResponse recoveryCodes =
        totpService.confirmSetup(AccountSessions.requireCurrentAccount(), request.code().value());
    accountSessions.addCodeFactor();
    return recoveryCodes;
  }

  /** Sends a code, which proves that the User can read emails to their address. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void startEmailCodes() {
    sendCode(AccountSessions.requireCurrentAccount());
  }

  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void turnOnEmailCodes(TwoFactorCodeRequest request) {
    AccountName user = AccountSessions.requireCurrentAccount();
    String code = request.code().value();
    if (!codeCheck.passes(user, () -> emailCodeService.useCode(user, code))) {
      throw new BusinessRuleException(TotpService.CODE_WRONG, "This code isn't right.");
    }
    userAccountService.turnOnEmailCodes(user);
    accountSessions.addCodeFactor();
  }

  /** AC14: also ends the recovery codes, and an app that was being set up. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void turnOffTotp() {
    totpService.turnOff(AccountSessions.requireCurrentAccount());
  }

  /** AC14: also cancels a code that was already sent. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void turnOffEmailCodes() {
    userAccountService.turnOffEmailCodes(AccountSessions.requireCurrentAccount());
  }

  /** Checks the limit (AC25) first, because a new code cancels the earlier one. */
  private void sendCode(AccountName user) {
    String email = userAccountService.getEmail(user);
    CountedEmail counted =
        emailLimitService
            .countEmail(LimitedEmail.TWO_FACTOR_CODE, email)
            .orElseThrow(UserTwoFactorService::tooManyCodes);
    emailLimitService.send(
        counted,
        () -> accountEmailService.sendTwoFactorCode(email, emailCodeService.createCode(user)));
  }

  private static BusinessRuleException tooManyCodes() {
    return new BusinessRuleException(
        TOO_MANY_EMAIL_CODES,
        "We can email you at most %d codes an hour. Use the last code we sent, or try again later."
            .formatted(LimitedEmail.TWO_FACTOR_CODE.getMaxPerHour()));
  }
}
