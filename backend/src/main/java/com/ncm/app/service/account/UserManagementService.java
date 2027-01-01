package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.SortRules;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.email.CountedEmail;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import com.ncm.app.util.EmailAddresses;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * What Admins do with User accounts (specs A2.2 AC7, A2.7 AC4 to AC8). Every change needs a recent
 * code.
 */
@Service
@RequiredArgsConstructor
public class UserManagementService {

  static final String TOO_MANY_EMAILS = "TOO_MANY_EMAILS";

  private static final String EMAIL = "email";

  /** Not every field: the order of the password hashes, for example, is nobody's business. */
  private static final Set<String> SORT_FIELDS = Set.of(EMAIL, "isSuspended", "isDeleted");

  private final UserAccountService userAccountService;
  private final UserListService userListService;
  private final UserHelpService userHelpService;
  private final AccountEmailService accountEmailService;
  private final EmailLimitService emailLimitService;
  private final BackgroundEmailService backgroundEmailService;
  private final AccountSessions accountSessions;

  @PreAuthorize("@accessRules.admin()")
  public Page<UserResponse> searchUsers(UserSearchRequest request, Pageable pageable) {
    return userListService.searchUsers(request, SortRules.sortedPage(pageable, SORT_FIELDS, EMAIL));
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public UserResponse suspendUser(UUID id) {
    UserResponse suspended = userAccountService.suspendUser(user(id));
    accountSessions.endAll(user(id));
    return suspended;
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public UserResponse unsuspendUser(UUID id) {
    return userAccountService.unsuspendUser(user(id));
  }

  /** Of a deleted account. A User who was also suspended stays suspended. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public UserResponse restoreUser(UUID id) {
    return userAccountService.restoreUser(user(id));
  }

  /** A2.7 AC5: the link goes only to the User. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void sendPasswordResetLink(UUID id) {
    String email = userAccountService.getEmail(user(id));
    CountedEmail counted = countEmail(LimitedEmail.USER_PASSWORD_RESET, email);
    SecretValue link = userHelpService.createPasswordResetLink(user(id));
    emailLimitService.send(
        counted, () -> accountEmailService.sendPasswordResetLink(user(id), email, link));
  }

  /** A2.7 AC6: tells the old address first. Without that email there is no link. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void requestEmailChange(UUID id, ChangeEmailRequest request) {
    String newEmail = EmailAddresses.normalize(request.newEmail());
    userHelpService.requireEmailChangeAllowed(user(id), newEmail);
    CountedEmail counted = countEmail(LimitedEmail.EMAIL_CHANGE, newEmail);
    String oldEmail = userAccountService.getEmail(user(id));
    emailLimitService.send(counted, () -> accountEmailService.sendEmailChangeNotice(oldEmail));
    SecretValue link = userHelpService.createEmailChangeLink(user(id), newEmail);
    emailLimitService.send(counted, () -> accountEmailService.sendEmailChangeLink(newEmail, link));
  }

  /** A2.7 AC7: email codes stay on. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void removeAuthenticatorApp(UUID id) {
    userHelpService.removeAuthenticatorApp(user(id));
    accountSessions.endAll(user(id));
    String email = userAccountService.getEmail(user(id));
    backgroundEmailService.sendInBackground(
        () -> accountEmailService.sendAuthenticatorAppRemovedNotice(email));
  }

  /** A2.7 AC8. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void releaseStation(UUID id, long stationId) {
    String callsign = userHelpService.releaseStation(user(id), stationId);
    String email = userAccountService.getEmail(user(id));
    backgroundEmailService.sendInBackground(
        () -> accountEmailService.sendStationReleasedNotice(email, callsign));
  }

  /** The same limit as when the User asks (A2.2 AC25), but an Admin is told about it. */
  private CountedEmail countEmail(LimitedEmail kind, String address) {
    return emailLimitService
        .countEmail(kind, address)
        .orElseThrow(() ->
            new BusinessRuleException(
                TOO_MANY_EMAILS,
                "This address got several of these emails in the last hour. Try again later."));
  }

  private static AccountName user(UUID id) {
    return new AccountName(AccountKind.USER, id);
  }
}
