package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.dto.account.SignUpAddressStatus;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.email.CountedEmail;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import com.ncm.app.util.EmailAddresses;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** How a User changes the email address of their account (spec A2.2 AC15). */
@Service
@RequiredArgsConstructor
public class EmailChangeService {

  static final String EMAIL_UNCHANGED = "EMAIL_UNCHANGED";

  private final UserAccountService userAccountService;
  private final OneUseLinkService oneUseLinkService;
  private final AccountEmailService accountEmailService;
  private final BackgroundEmailService backgroundEmailService;
  private final EmailLimitService emailLimitService;

  /** Over the limit for the new address (AC25), the answer is the same and nothing changes. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void requestChange(ChangeEmailRequest request) {
    AccountName user = AccountSessions.requireCurrentAccount();
    String newEmail = EmailAddresses.normalize(request.newEmail());
    String oldEmail = userAccountService.getEmail(user);
    if (newEmail.equals(oldEmail)) {
      throw new BusinessRuleException(EMAIL_UNCHANGED, "This is already your email address.");
    }
    emailLimitService
        .countEmail(LimitedEmail.EMAIL_CHANGE, newEmail)
        .ifPresent(counted ->
            emailLimitService.send(counted, () -> sendEmails(user, oldEmail, newEmail, counted)));
  }

  /**
   * Only for the User who asked, logged in, and never for an Admin who acts as them (A2.7 AC11).
   * Otherwise a stranger who gets the link because of a typing mistake could take over the account
   * with it.
   */
  @PreAuthorize("@accessRules.userInPerson()")
  public void confirmChange(ConfirmEmailChangeRequest request) {
    userAccountService.changeEmailFromLink(
        AccountSessions.requireCurrentAccount(), request.token());
  }

  /**
   * Tells the old address first: without that email there is no link. The link is made even if the
   * new address has an account, because it cancels the earlier one. If it didn't, trying the
   * earlier link would show whether the address has an account.
   */
  private void sendEmails(
      AccountName user, String oldEmail, String newEmail, CountedEmail counted) {
    accountEmailService.sendEmailChangeNotice(oldEmail);
    SecretValue link = oneUseLinkService.createEmailChangeLink(user.toString(), newEmail);
    backgroundEmailService.sendInBackground(
        () -> emailLimitService.send(counted, () -> sendToNewAddress(newEmail, link)));
  }

  /** Only this email tells whether the new address already has an account. */
  private void sendToNewAddress(String newEmail, SecretValue link) {
    if (userAccountService.getSignUpStatus(newEmail) == SignUpAddressStatus.FREE) {
      accountEmailService.sendEmailChangeLink(newEmail, link);
    } else {
      accountEmailService.sendEmailChangeAddressInUse(newEmail);
    }
  }
}
