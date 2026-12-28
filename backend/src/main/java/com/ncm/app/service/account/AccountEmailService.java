package com.ncm.app.service.account;

import com.ncm.app.config.SiteSettings;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.email.EmailService;
import com.ncm.app.util.EmailAddresses;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The emails about accounts (spec A2.2 §3.2, §3.3). Call it after the change has committed: it has
 * no transaction of its own, and sending inside one is refused (decision 0003). If an email can't
 * be sent, the caller's data stays, and calling again sends a new link (AC20).
 */
@Service
@RequiredArgsConstructor
public class AccountEmailService {

  private static final String LINK = "link";
  private static final String LOGIN_PAGE = "loginPage";

  private final OneUseLinkService oneUseLinkService;
  private final EmailService emailService;
  private final SiteSettings siteSettings;

  public void sendSignUpLink(String email) {
    String holder = EmailAddresses.normalize(email);
    SecretValue link = oneUseLinkService.createLink(LinkPurpose.SIGN_UP, holder);
    send(email, "sign-up-confirmation", Map.of(LINK, link));
  }

  /** Instead of a sign-up link, if the address already has an account. */
  public void sendAccountExists(String email) {
    send(email, "sign-up-account-exists", loginPage());
  }

  /** Instead of a sign-up link, if the account with this address was deleted. */
  public void sendAccountIsDeleted(String email) {
    send(email, "sign-up-account-deleted", Map.of());
  }

  /** Says which account it is for, because a User and an Admin may have the same address. */
  public void sendPasswordResetLink(AccountName account, String email) {
    SecretValue link = oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, account.toString());
    String accountKind = account.kind() == AccountKind.ADMIN ? "Admin" : "User";
    send(email, "password-reset", Map.of("accountKind", accountKind, LINK, link));
  }

  public void sendTwoFactorCode(String email, SecretValue code) {
    send(email, "two-factor-code", Map.of("code", code));
  }

  public void sendEmailChangeLink(AccountName account, String newEmail) {
    SecretValue link =
        oneUseLinkService.createEmailChangeLink(
            account.toString(), EmailAddresses.normalize(newEmail));
    send(newEmail, "email-change-confirmation", Map.of(LINK, link));
  }

  /** AC15: the old address is told when the change is requested. */
  public void sendEmailChangeNotice(String oldEmail) {
    send(oldEmail, "email-change-notice", loginPage());
  }

  /** AC16. */
  public void sendAccountDeletedNotice(String email) {
    send(email, "account-deleted-notice", Map.of());
  }

  public void sendAdminInvitation(String email) {
    String holder = EmailAddresses.normalize(email);
    SecretValue link = oneUseLinkService.createLink(LinkPurpose.ADMIN_INVITATION, holder);
    send(email, "admin-invitation", Map.of(LINK, link));
  }

  private Map<String, String> loginPage() {
    return Map.of(LOGIN_PAGE, siteSettings.addressOf("/login"));
  }

  /**
   * To the address as it is saved. Some letters change into others in {@code normalize}, so an
   * email to the address as typed could give a stranger a link to someone else's account.
   */
  private void send(String email, String templateKey, Map<String, ?> values) {
    String address = EmailAddresses.normalize(email);
    EmailDetails details = new EmailDetails(List.of(address), null, null, null, null, null);
    emailService.sendEmailTemplate(details, templateKey, values);
  }
}
