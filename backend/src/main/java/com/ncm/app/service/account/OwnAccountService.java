package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.dto.account.ChangePasswordRequest;
import com.ncm.app.dto.account.ChangePhoneNumberRequest;
import com.ncm.app.dto.account.ChangePreferencesRequest;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.login.NewPasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** What a User sees and changes on their own account (spec A2.2 §3.3). */
@Service
@RequiredArgsConstructor
public class OwnAccountService {

  private final UserAccountService userAccountService;
  private final NewPasswordService newPasswordService;
  private final AccountSessions accountSessions;
  private final BackgroundEmailService backgroundEmailService;
  private final AccountEmailService accountEmailService;

  @PreAuthorize("@accessRules.user()")
  public AccountResponse getAccount() {
    return userAccountService.getAccount(AccountSessions.requireCurrentAccount());
  }

  /** AC14. Gives no access to the account, so it needs no recent login (AC17). */
  @PreAuthorize("@accessRules.user()")
  public AccountResponse changePhoneNumber(ChangePhoneNumberRequest request) {
    return userAccountService.changePhoneNumber(
        AccountSessions.requireCurrentAccount(), request.phoneNumber());
  }

  /** AC18. */
  @PreAuthorize("@accessRules.user()")
  public AccountResponse changePreferences(ChangePreferencesRequest request) {
    return userAccountService.changeDarkMode(
        AccountSessions.requireCurrentAccount(), request.isDarkMode());
  }

  /**
   * AC14: also logs the User out in every other browser. Not in a transaction, because the password
   * check asks an external service.
   */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void changePassword(ChangePasswordRequest request) {
    AccountName user = AccountSessions.requireCurrentAccount();
    String passwordHash = newPasswordService.hashNewPassword(request.newPassword());
    userAccountService.changePassword(user, passwordHash);
    accountSessions.endOthers(user);
  }

  /** AC16: the deletion stands even if the email about it can't be sent. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void deleteAccount() {
    AccountName user = AccountSessions.requireCurrentAccount();
    String email = userAccountService.getEmail(user);
    userAccountService.deleteUser(user);
    accountSessions.endAll(user);
    backgroundEmailService.sendInBackground(
        () -> accountEmailService.sendAccountDeletedNotice(email));
  }
}
