package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.login.TotpService;
import com.ncm.app.service.station.ClaimRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What Admins change to help a User, each together with its record (spec A2.7 AC5 to AC10). Doesn't
 * check who is calling: {@link UserManagementService} and {@link ImpersonationService} do.
 */
@Service
@RequiredArgsConstructor
public class UserHelpService {

  static final String USER_NOT_ACTIVE = "USER_NOT_ACTIVE";
  static final String AUTHENTICATOR_APP_MISSING = "AUTHENTICATOR_APP_MISSING";

  private final UserAccountRepository userAccountRepository;
  private final OneUseLinkService oneUseLinkService;
  private final TotpService totpService;
  private final ClaimRecordService claimRecordService;
  private final AdminActionService adminActionService;

  /** Cancels the earlier link. */
  @Transactional
  public SecretValue createPasswordResetLink(AccountName account) {
    findActiveUser(account);
    adminActionService.recordAction(
        AdminActionKind.USER_PASSWORD_RESET_REQUESTED, account.id().toString());
    return oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, account.toString());
  }

  /** Also refuses the address of a deleted account, like a sign-up. */
  @Transactional(readOnly = true)
  public void requireEmailChangeAllowed(AccountName account, String newEmail) {
    findActiveUser(account);
    if (userAccountRepository.findByEmail(newEmail).isPresent()) {
      throw UserAccountService.emailInUse();
    }
  }

  /** Nothing changes until this link is confirmed, but it cancels the earlier one. */
  @Transactional
  public SecretValue createEmailChangeLink(AccountName account, String newEmail) {
    findActiveUser(account);
    adminActionService.recordAction(
        AdminActionKind.USER_EMAIL_CHANGE_REQUESTED, account.id().toString());
    return oneUseLinkService.createEmailChangeLink(account.toString(), newEmail);
  }

  /**
   * Removes the recovery codes too. Without an app, nothing may ask for one any more, or a User
   * with email codes couldn't log in.
   */
  @Transactional
  public void removeAuthenticatorApp(AccountName account) {
    UserAccount user = findActiveUser(account);
    if (!totpService.isOn(account)) {
      throw new BusinessRuleException(
          AUTHENTICATOR_APP_MISSING, "This User has no authenticator app.");
    }
    totpService.turnOff(account);
    user.stopRequiringApp();
    adminActionService.recordAction(
        AdminActionKind.USER_AUTHENTICATOR_APP_REMOVED, account.id().toString());
  }

  /** Also for a suspended User. Returns the callsign. */
  @Transactional
  public String releaseStation(AccountName account, long stationId) {
    String callsign = claimRecordService.releaseStation(account, stationId);
    adminActionService.recordAction(
        AdminActionKind.USER_STATION_RELEASED, account.id().toString(), "Station " + stationId);
    return callsign;
  }

  @Transactional(readOnly = true)
  public void requireActiveUser(AccountName account) {
    findActiveUser(account);
  }

  @Transactional
  public void recordImpersonationStart(AccountName account) {
    findActiveUser(account);
    adminActionService.recordAction(
        AdminActionKind.USER_IMPERSONATION_STARTED, account.id().toString());
  }

  @Transactional
  public void recordImpersonationEnd(AccountName account) {
    adminActionService.recordAction(
        AdminActionKind.USER_IMPERSONATION_ENDED, account.id().toString());
  }

  private UserAccount findActiveUser(AccountName account) {
    UserAccount user =
        userAccountRepository
            .findById(account.id())
            .orElseThrow(() -> new NotFoundException("This User account doesn't exist."));
    if (user.isSuspended() || user.isDeleted()) {
      throw new BusinessRuleException(
          USER_NOT_ACTIVE, "This User is suspended or deleted. Change that first.");
    }
    return user;
  }
}
