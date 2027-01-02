package com.ncm.app.service.account;

import com.ncm.app.config.SiteSettings;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.email.EmailService;
import com.ncm.app.util.EmailAddresses;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * The emails about accounts (spec A2.2 §3.2, §3.3). Call it after the change has committed: it has
 * no transaction of its own, and sending inside one is refused (decision 0003). If an email can't
 * be sent, the caller's data stays, and calling again sends a new link (AC20).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountEmailService {

  private static final String LINK = "link";
  private static final String LOGIN_PAGE = "loginPage";
  private static final String GROUPS_PAGE = "groupsPage";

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
    sendPasswordResetLink(
        account,
        email,
        oneUseLinkService.createLink(LinkPurpose.PASSWORD_RESET, account.toString()));
  }

  /** For a link that was made together with its record. */
  public void sendPasswordResetLink(AccountName account, String email, SecretValue link) {
    String accountKind = account.kind() == AccountKind.ADMIN ? "Admin" : "User";
    send(email, "password-reset", Map.of("accountKind", accountKind, LINK, link));
  }

  public void sendTwoFactorCode(String email, SecretValue code) {
    send(email, "two-factor-code", Map.of("code", code));
  }

  /** The caller makes the link, before it is known whether the new address has an account. */
  public void sendEmailChangeLink(String newEmail, SecretValue link) {
    send(newEmail, "email-change-confirmation", Map.of(LINK, link));
  }

  /** Instead of the link, if the new address already has an account, also a deleted one. */
  public void sendEmailChangeAddressInUse(String newEmail) {
    send(newEmail, "email-change-address-in-use", Map.of());
  }

  /** AC15: the old address is told when the change is requested. */
  public void sendEmailChangeNotice(String oldEmail) {
    send(oldEmail, "email-change-notice", loginPage());
  }

  /** Admins have no account page: a password reset is how they cancel the request. */
  public void sendAdminEmailChangeNotice(String oldEmail) {
    String resetPage = siteSettings.addressOf("/admin/password-reset");
    send(oldEmail, "admin-email-change-notice", Map.of("resetPage", resetPage));
  }

  /** AC16. */
  public void sendAccountDeletedNotice(String email) {
    send(email, "account-deleted-notice", Map.of());
  }

  /** Spec A2.7 AC7. */
  public void sendAuthenticatorAppRemovedNotice(String email) {
    send(email, "authenticator-app-removed-notice", loginPage());
  }

  /** Spec A2.7 AC9. */
  public void sendImpersonationNotice(String email) {
    send(email, "impersonation-notice", Map.of());
  }

  /** Spec A2.7 AC8. */
  public void sendStationReleasedNotice(String email, String callsign) {
    send(email, "station-released-notice", Map.of("callsign", callsign));
  }

  /** Spec A3.2 AC10: the same words with and without an account. */
  public void sendGroupInvitation(String email) {
    send(
        email,
        "group-invitation",
        Map.of(GROUPS_PAGE, groupsPage(), "signUpPage", siteSettings.addressOf("/signup")));
  }

  /** Spec A3.2 AC9. */
  public void sendGroupManagerNotice(String email) {
    send(email, "group-manager-notice", Map.of(GROUPS_PAGE, groupsPage()));
  }

  /** Spec A3.7 AC2. */
  public void sendGroupManagerNoticeByAdmin(String email) {
    send(email, "group-manager-notice-by-admin", Map.of(GROUPS_PAGE, groupsPage()));
  }

  /** Spec A3.3 AC7. */
  public void sendGroupDeletedNotice(String email) {
    send(email, "group-deleted-notice", Map.of(GROUPS_PAGE, groupsPage()));
  }

  public void sendAdminInvitation(AccountName invited, String email) {
    SecretValue link =
        oneUseLinkService.createLink(LinkPurpose.ADMIN_INVITATION, invited.toString());
    send(email, "admin-invitation", Map.of(LINK, link));
  }

  private String groupsPage() {
    return siteSettings.addressOf("/groups");
  }

  private Map<String, String> loginPage() {
    return Map.of(LOGIN_PAGE, siteSettings.addressOf("/login"));
  }

  /**
   * To the address as it is saved. Some letters change into others in {@code normalize}, so an
   * email to the address as typed could give a stranger a link to someone else's account.
   *
   * <p>The person can't fix a missing key, so any refusal gets the same answer as a failed email.
   */
  private void send(String email, String templateKey, Map<String, ?> values) {
    String address = EmailAddresses.normalize(email);
    EmailDetails details = new EmailDetails(List.of(address), null, null, null, null, null);
    try {
      emailService.sendEmailTemplate(details, templateKey, values);
    } catch (BusinessRuleException exception) {
      log.error("The email {} couldn't be sent: {}", templateKey, exception.getCode());
      throw new ExternalServiceException(
          EmailService.NOT_SENT, "The email couldn't be sent. Try again later.");
    }
  }
}
