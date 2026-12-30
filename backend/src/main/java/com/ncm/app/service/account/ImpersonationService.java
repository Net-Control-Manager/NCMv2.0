package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.config.security.Impersonation;
import com.ncm.app.dto.ImpersonationResponse;
import com.ncm.app.service.login.AccessRules;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * Lets an Admin act as a User for a short time (spec A2.7 AC9 to AC13). What they may do then is up
 * to {@link AccessRules#user()}. Has no transaction, because it sends an email (decision 0003).
 */
@Service
@RequiredArgsConstructor
public class ImpersonationService {

  private final UserHelpService userHelpService;
  private final UserAccountService userAccountService;
  private final AccountEmailService accountEmailService;
  private final AccountSessions accountSessions;
  private final AccessRules accessRules;

  /** AC9: tells the User first. Without that email the Admin can't act as them. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void start(UUID userId) {
    AccountName user = new AccountName(AccountKind.USER, userId);
    userHelpService.requireActiveUser(user);
    accountEmailService.sendImpersonationNotice(userAccountService.getEmail(user));
    userHelpService.recordImpersonationStart(user);
    accountSessions.startImpersonation(user);
  }

  /** AC10: also after the time is over. */
  @PreAuthorize("@accessRules.impersonating()")
  public void stop() {
    end();
  }

  /**
   * Empty if nobody is impersonated. When it is over, this returns to the Admin's own login. Until
   * then the rules already refuse everything.
   */
  public Optional<ImpersonationResponse> findCurrent() {
    if (accessRules.isImpersonationOver()) {
      end();
    }
    return AccountSessions.currentImpersonation().map(this::toResponse);
  }

  private void end() {
    userHelpService.recordImpersonationEnd(AccountSessions.requireCurrentAccount());
    accountSessions.endImpersonation();
  }

  private ImpersonationResponse toResponse(Impersonation impersonation) {
    return new ImpersonationResponse(
        userAccountService.getEmail(AccountSessions.requireCurrentAccount()),
        impersonation.timeLeft().toSeconds());
  }
}
