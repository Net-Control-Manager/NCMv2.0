package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.VisitorType;
import com.ncm.app.dto.account.CompletePasswordResetRequest;
import com.ncm.app.dto.account.PasswordResetLinkRequest;
import com.ncm.app.dto.account.PasswordResetResponse;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import com.ncm.app.service.login.NewPasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** For someone who forgot their password (spec A2.2 AC13). Open to everyone. */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

  private final BackgroundEmailService backgroundEmailService;
  private final EmailLimitService emailLimitService;
  private final AccountEmailService accountEmailService;
  private final AccountPasswordService accountPasswordService;
  private final NewPasswordService newPasswordService;
  private final AccountSessions accountSessions;

  /** Never says or shows that an Admin account has this address (AC4). */
  public void requestUserLink(PasswordResetLinkRequest request) {
    sendLinkInBackground(LimitedEmail.USER_PASSWORD_RESET, AccountKind.USER, request.email());
  }

  public void requestAdminLink(PasswordResetLinkRequest request) {
    sendLinkInBackground(LimitedEmail.ADMIN_PASSWORD_RESET, AccountKind.ADMIN, request.email());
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

  /**
   * Checks the limit (AC25) and looks the address up in the background too, so the answer's timing
   * reveals nothing. The limit comes first, because a new link cancels the earlier one.
   */
  private void sendLinkInBackground(LimitedEmail limitedEmail, AccountKind kind, String email) {
    backgroundEmailService.sendInBackground(() ->
        emailLimitService
            .countEmail(limitedEmail, email)
            .ifPresent(counted ->
                emailLimitService.send(counted, () -> sendLinkIfResettable(kind, email))));
  }

  private void sendLinkIfResettable(AccountKind kind, String email) {
    accountPasswordService
        .findResettableAccount(kind, email)
        .ifPresent(account -> accountEmailService.sendPasswordResetLink(account, email));
  }
}
