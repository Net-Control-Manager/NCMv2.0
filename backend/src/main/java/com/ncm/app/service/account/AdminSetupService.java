package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.account.AdminSetupResponse;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.dto.login.TotpSetupResponse;
import com.ncm.app.service.login.NewPasswordService;
import com.ncm.app.service.login.TotpService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** The only thing a new Admin can do until it is complete (spec A2.2 AC2). */
@Service
@RequiredArgsConstructor
public class AdminSetupService {

  private final AdminAccountService adminAccountService;
  private final TotpService totpService;
  private final NewPasswordService newPasswordService;
  private final AccountSessions accountSessions;

  /** Can be repeated: only the latest secret works. */
  @PreAuthorize("@accessRules.adminInSetup()")
  public AdminSetupResponse startTotp() {
    AccountName admin = AccountSessions.requireCurrentAccount();
    TotpSetupResponse totp = totpService.startSetup(admin, adminAccountService.getEmail(admin));
    return new AdminSetupResponse(
        totp.secret(), totp.setupUri(), adminAccountService.needsNewPassword(admin));
  }

  /**
   * After this the Admin is fully logged in here, and logged out everywhere else, because someone
   * else may have used the initial password. Not in a transaction, because the password check asks
   * an external service.
   */
  @PreAuthorize("@accessRules.adminInSetup()")
  public RecoveryCodesResponse completeSetup(CompleteAdminSetupRequest request) {
    AccountName admin = AccountSessions.requireCurrentAccount();
    String passwordHash =
        request.newPassword() == null
            ? null
            : newPasswordService.hashNewPassword(request.newPassword());
    RecoveryCodesResponse recoveryCodes =
        adminAccountService.completeSetup(admin, request, passwordHash);
    accountSessions.endOthers(admin);
    accountSessions.addCodeFactor();
    return recoveryCodes;
  }
}
