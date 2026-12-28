package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.account.CompleteSignUpRequest;
import com.ncm.app.dto.account.SignUpRequest;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import com.ncm.app.service.login.NewPasswordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** How a guest becomes a User (spec A2.2 §3.2). Open to everyone. */
@Service
@RequiredArgsConstructor
public class SignUpService {

  private final BackgroundEmailService backgroundEmailService;
  private final EmailLimitService emailLimitService;
  private final AccountEmailService accountEmailService;
  private final UserAccountService userAccountService;
  private final NewPasswordService newPasswordService;
  private final AccountSessions accountSessions;

  /**
   * Only the email tells whether the address already has an account (AC8). Over the limit (AC25)
   * nothing is sent. That is checked in the background too, so the answer never shows it.
   */
  public void requestLink(SignUpRequest request) {
    backgroundEmailService.sendInBackground(() -> sendWithinLimit(request.email()));
  }

  /**
   * Creates the account and logs this browser in to it. Not in a transaction, because the password
   * check asks an external service. It comes first, so a refused password doesn't use up the link.
   */
  public void completeSignUp(CompleteSignUpRequest request) {
    String passwordHash = newPasswordService.hashNewPassword(request.password());
    AccountName user =
        userAccountService.createUserFromLink(request.token(), passwordHash, request.phoneNumber());
    accountSessions.signIn(user);
  }

  private void sendWithinLimit(String email) {
    emailLimitService
        .countEmail(LimitedEmail.SIGN_UP, email)
        .ifPresent(counted -> emailLimitService.send(counted, () -> sendEmailFor(email)));
  }

  private void sendEmailFor(String email) {
    switch (userAccountService.getSignUpStatus(email)) {
      case FREE -> accountEmailService.sendSignUpLink(email);
      case IN_USE -> accountEmailService.sendAccountExists(email);
      case DELETED -> accountEmailService.sendAccountIsDeleted(email);
    }
  }
}
