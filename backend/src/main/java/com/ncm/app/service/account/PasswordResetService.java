package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.VisitorType;
import com.ncm.app.dto.account.CompletePasswordResetRequest;
import com.ncm.app.dto.account.PasswordResetLinkRequest;
import com.ncm.app.dto.account.PasswordResetResponse;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.login.NewPasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** For someone who forgot their password (spec A2.2 AC13). Open to everyone. */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

  private final BackgroundEmailService backgroundEmailService;
  private final AccountEmailService accountEmailService;
  private final AccountPasswordService accountPasswordService;
  private final NewPasswordService newPasswordService;
  private final AccountSessions accountSessions;

  /** Never says or shows that an Admin account has this address (AC4). */
  public void requestUserLink(PasswordResetLinkRequest request) {
    sendLinkInBackground(AccountKind.USER, request.email());
  }

  public void requestAdminLink(PasswordResetLinkRequest request) {
    sendLinkInBackground(AccountKind.ADMIN, request.email());
  }

  /**
   * Changes the password and logs the account out everywhere. Logs nobody in, so 2FA is still asked
   * for. Not in a transaction, because the password check asks an external service. It comes first,
   * so a refused password doesn't use up the link.
   *
   * @param address the caller's internet address
   */
  public PasswordResetResponse completeReset(CompletePasswordResetRequest request, String address) {
    String passwordHash = newPasswordService.hashNewPassword(request.password());
    AccountName account =
        accountPasswordService.resetPassword(request.token(), passwordHash, address);
    accountSessions.endAll(account);
    return new PasswordResetResponse(VisitorType.valueOf(account.kind().name()));
  }

  /** Looks the address up in the background too, so the answer's timing reveals nothing. */
  private void sendLinkInBackground(AccountKind kind, String email) {
    backgroundEmailService.sendInBackground(() ->
        accountPasswordService
            .findResettableAccount(kind, email)
            .ifPresent(account -> accountEmailService.sendPasswordResetLink(account, email)));
  }
}
