package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.dto.account.SignUpAddressStatus;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.email.BackgroundEmailService;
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

  /**
   * Tells the old address first: without that email there is no link. The link is made even if the
   * new address has an account, because it cancels the earlier one. If it didn't, trying the
   * earlier link would show whether the address has an account.
   */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void requestChange(ChangeEmailRequest request) {
    AccountName user = AccountSessions.requireCurrentAccount();
    String newEmail = EmailAddresses.normalize(request.newEmail());
    String oldEmail = userAccountService.getEmail(user);
    if (newEmail.equals(oldEmail)) {
      throw new BusinessRuleException(EMAIL_UNCHANGED, "This is already your email address.");
    }
    accountEmailService.sendEmailChangeNotice(oldEmail);
    SecretValue link = oneUseLinkService.createEmailChangeLink(user.toString(), newEmail);
    backgroundEmailService.sendInBackground(() -> sendToNewAddress(newEmail, link));
  }

  /**
   * Only for the User who asked, logged in. Otherwise a stranger who gets the link because of a
   * typing mistake could take over the account with it.
   */
  @PreAuthorize("@accessRules.user()")
  public void confirmChange(ConfirmEmailChangeRequest request) {
    userAccountService.changeEmailFromLink(
        AccountSessions.requireCurrentAccount(), request.token());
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
