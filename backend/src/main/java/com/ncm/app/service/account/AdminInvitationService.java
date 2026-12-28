package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.account.AcceptAdminInvitationRequest;
import com.ncm.app.service.login.NewPasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** How an invited Admin starts (spec A2.2 AC6). Open to everyone who has a working link. */
@Service
@RequiredArgsConstructor
public class AdminInvitationService {

  private final NewPasswordService newPasswordService;
  private final AdminAccountService adminAccountService;
  private final AccountSessions accountSessions;

  /**
   * Saves the password and logs this browser in, where only the setup is open. Not in a
   * transaction, because the password check asks an external service. It comes first, so a refused
   * password doesn't use up the link.
   */
  public void acceptInvitation(AcceptAdminInvitationRequest request) {
    String passwordHash = newPasswordService.hashNewPassword(request.password());
    AccountName admin = adminAccountService.choosePasswordFromLink(request.token(), passwordHash);
    accountSessions.endAll(admin);
    accountSessions.signIn(admin);
  }
}
