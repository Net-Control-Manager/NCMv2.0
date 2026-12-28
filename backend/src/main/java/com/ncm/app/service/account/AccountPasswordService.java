package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.login.LoginPauseService;
import com.ncm.app.service.login.TwoFactorService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stored part of a password reset, for both kinds of account (spec A2.2 AC13). */
@Service
@RequiredArgsConstructor
public class AccountPasswordService {

  private final OneUseLinkService oneUseLinkService;
  private final UserAccountService userAccountService;
  private final AdminAccountService adminAccountService;
  private final LoginPauseService loginPauseService;
  private final TwoFactorService twoFactorService;

  /**
   * Leaves out Users who are suspended or deleted, removed Admins, and Admins who haven't completed
   * their setup: those need the password they were given (AC2) or a new invitation (AC6).
   */
  @Transactional(readOnly = true)
  public Optional<AccountName> findResettableAccount(AccountKind kind, String email) {
    return switch (kind) {
      case USER -> userAccountService.findActiveUser(email);
      case ADMIN -> adminAccountService.findAdminWithCompletedSetup(email);
    };
  }

  /**
   * Uses up the link and changes the password, or neither. The account is checked again, because it
   * may have been suspended after the link was sent.
   *
   * <p>Wrong passwords from this internet address no longer count, or the person would have to wait
   * before using their new password. This gives no help with guessing: only someone with the
   * emailed link gets here. Wrong 2FA codes still count. Otherwise each reset would allow more
   * guesses.
   *
   * <p>A User with an authenticator app must use it for the next login (AC24).
   */
  @Transactional
  public AccountName resetPassword(SecretValue linkToken, String passwordHash, String address) {
    String holder = oneUseLinkService.useLink(LinkPurpose.PASSWORD_RESET, linkToken).holder();
    AccountName account = AccountName.parse(holder);
    String email = getEmail(account);
    if (!findResettableAccount(account.kind(), email).equals(Optional.of(account))) {
      throw OneUseLinkService.linkInvalid();
    }
    changePassword(account, passwordHash);
    loginPauseService.clearPasswordAttempts(account.kind(), email, address);
    return account;
  }

  private String getEmail(AccountName account) {
    return switch (account.kind()) {
      case USER -> userAccountService.getEmail(account);
      case ADMIN -> adminAccountService.getEmail(account);
    };
  }

  private void changePassword(AccountName account, String passwordHash) {
    switch (account.kind()) {
      case USER -> {
        userAccountService.changePassword(account, passwordHash);
        twoFactorService.requireAppAfterReset(account);
      }
      case ADMIN -> adminAccountService.changePassword(account, passwordHash);
    }
  }
}
