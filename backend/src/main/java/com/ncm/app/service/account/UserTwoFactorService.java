package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.dto.login.TotpSetupResponse;
import com.ncm.app.dto.login.TwoFactorCodeRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.service.email.EmailService;
import com.ncm.app.service.login.CodeCheck;
import com.ncm.app.service.login.EmailCodeService;
import com.ncm.app.service.login.TotpService;
import com.ncm.app.service.login.TwoFactorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * How a User turns on 2FA and gets codes by email (spec A2.2 AC12). Without transactions of its
 * own, because emails are sent after the code is saved (decision 0003).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserTwoFactorService {

  static final String EMAIL_CODES_OFF = "EMAIL_CODES_OFF";

  private final UserAccountService userAccountService;
  private final AccountEmailService accountEmailService;
  private final TwoFactorService twoFactorService;
  private final TotpService totpService;
  private final EmailCodeService emailCodeService;
  private final CodeCheck codeCheck;
  private final AccountSessions accountSessions;

  /** For the second login step, and to confirm a sensitive action later. */
  @PreAuthorize("@accessRules.userWithPassword()")
  public void sendLoginCode() {
    AccountName user = currentUser();
    if (!twoFactorService.usesEmailCodes(user)) {
      throw new BusinessRuleException(EMAIL_CODES_OFF, "This account doesn't use email codes.");
    }
    sendCode(user);
  }

  /** Can be repeated: only the latest secret works. An earlier app works until the new one does. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public TotpSetupResponse startTotp() {
    AccountName user = currentUser();
    return totpService.startSetup(user, userAccountService.getEmail(user));
  }

  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public RecoveryCodesResponse turnOnTotp(TwoFactorCodeRequest request) {
    RecoveryCodesResponse recoveryCodes =
        totpService.confirmSetup(currentUser(), request.code().value());
    accountSessions.addCodeFactor();
    return recoveryCodes;
  }

  /** Sends a code, which proves that the User can read emails to their address. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void startEmailCodes() {
    sendCode(currentUser());
  }

  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void turnOnEmailCodes(TwoFactorCodeRequest request) {
    AccountName user = currentUser();
    String code = request.code().value();
    if (!codeCheck.passes(user, () -> emailCodeService.useCode(user, code))) {
      throw new BusinessRuleException(TotpService.CODE_WRONG, "This code isn't right.");
    }
    userAccountService.turnOnEmailCodes(user);
    accountSessions.addCodeFactor();
  }

  /** A User can't fix a missing key, so any refusal gets the same answer as a failed email. */
  private void sendCode(AccountName user) {
    String email = userAccountService.getEmail(user);
    SecretValue code = emailCodeService.createCode(user);
    try {
      accountEmailService.sendTwoFactorCode(email, code);
    } catch (BusinessRuleException exception) {
      log.error("A 2FA code couldn't be sent: {}", exception.getCode());
      throw new ExternalServiceException(
          EmailService.NOT_SENT, "The email couldn't be sent. Try again later.");
    }
  }

  private static AccountName currentUser() {
    return AccountSessions.currentAccount().orElseThrow();
  }
}
