package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.account.AccountEmailRepository;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.dto.account.AdminSearchRequest;
import com.ncm.app.dto.account.ChangeAdminRequest;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import com.ncm.app.dto.account.UsedLink;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.exception.PermissionDeniedException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.account.AdminAccount;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.login.TotpService;
import com.ncm.app.util.EmailAddresses;
import com.ncm.app.util.PhoneNumbers;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored data of Admin accounts. The services that use it check who is calling. Only the
 * protection of owners is here, next to the changes, so no caller can forget it.
 */
@Service
@RequiredArgsConstructor
public class AdminAccountService {

  static final String PASSWORD_UNCHANGED = "PASSWORD_UNCHANGED";
  static final String PASSWORD_REQUIRED = "PASSWORD_REQUIRED";
  static final String LAST_ACTIVE_ADMIN = "LAST_ACTIVE_ADMIN";
  static final String ADMIN_SETUP_OPEN = "ADMIN_SETUP_OPEN";
  static final String ADMIN_IS_OWNER = "ADMIN_IS_OWNER";

  private final AdminAccountRepository adminAccountRepository;
  private final AccountEmailRepository accountEmailRepository;
  private final AdminAccountMapper adminAccountMapper;
  private final OneUseLinkService oneUseLinkService;
  private final TotpService totpService;
  private final PasswordEncoder passwordEncoder;
  private final AdminActionService adminActionService;

  /** AC1. */
  @Transactional
  public void createFirstAdmin(String email, String passwordHash) {
    AdminAccount firstAdmin =
        adminAccountRepository.save(
            AdminAccount.firstAdmin(EmailAddresses.normalize(email), passwordHash));
    adminActionService.recordFirstAdmin(firstAdmin.getId());
  }

  /** Also of a removed Admin. */
  @Transactional(readOnly = true)
  public String getEmail(AccountName account) {
    return adminAccountRepository
        .findById(account.id())
        .map(AdminAccount::getEmail)
        .orElseThrow(AdminAccountService::notFound);
  }

  /** An Admin with TOTP has completed the setup: see {@link #completeSetup}. */
  @Transactional(readOnly = true)
  public Optional<AccountName> findAdminWithCompletedSetup(String email) {
    return adminAccountRepository
        .findActiveByEmail(EmailAddresses.normalize(email))
        .map(AdminAccountService::nameOf)
        .filter(totpService::isOn);
  }

  @Transactional(readOnly = true)
  public Page<AdminResponse> searchAdmins(AdminSearchRequest request, Pageable pageable) {
    return adminAccountRepository
        .searchActive(request.text().strip(), request.isSetupComplete(), pageable)
        .map(this::toResponse);
  }

  @Transactional(readOnly = true)
  public AdminResponse getAdmin(AccountName account) {
    return toResponse(findAdmin(account));
  }

  /**
   * Adds an Admin who has no password yet, or finds the one who was invited before. A removed
   * Admin's address gets a new account, without the old password, app or recovery codes (AC6).
   */
  @Transactional
  public AccountName addInvitedAdmin(String email) {
    String address = EmailAddresses.normalize(email);
    adminAccountRepository.insertIfAddressIsFree(new AdminAccount(address, null));
    AccountName invited =
        adminAccountRepository
            .findActiveByEmail(address)
            .map(AdminAccountService::nameOf)
            .filter(admin -> !totpService.isOn(admin))
            .orElseThrow(AdminAccountService::emailInUse);
    adminActionService.recordAction(AdminActionKind.ADMIN_INVITED, invited.id().toString());
    return invited;
  }

  /** Uses up an invitation. Its Admin can log in now, but only to complete the setup. */
  @Transactional
  public AccountName choosePasswordFromLink(SecretValue linkToken, String passwordHash) {
    UsedLink link = oneUseLinkService.useLink(LinkPurpose.ADMIN_INVITATION, linkToken);
    AccountName invited = AccountName.parse(link.holder());
    adminAccountRepository
        .findActiveById(invited.id())
        .filter(admin -> !totpService.isOn(invited))
        .orElseThrow(OneUseLinkService::linkInvalid)
        .changePassword(passwordHash);
    adminActionService.recordOwnAction(AdminActionKind.ADMIN_INVITATION_ACCEPTED, invited);
    return invited;
  }

  @Transactional
  public AdminResponse changeDetails(AccountName account, ChangeAdminRequest request) {
    AdminAccount admin = findAdminToChange(account);
    admin.changeName(request.firstName(), request.lastName());
    admin.changePhoneNumber(PhoneNumbers.normalize(request.phoneNumber()));
    adminActionService.recordAction(AdminActionKind.ADMIN_DETAILS_CHANGED, account.id().toString());
    return toResponse(admin);
  }

  /** An Admin whose setup is open can't confirm a new address: remove them and invite it. */
  @Transactional(readOnly = true)
  public void requireEmailChangeAllowed(AccountName account, String newEmail) {
    findAdminToChange(account);
    if (!totpService.isOn(account)) {
      throw new BusinessRuleException(
          ADMIN_SETUP_OPEN,
          "This Admin hasn't completed the setup. Remove them, and invite the right address.");
    }
    if (adminAccountRepository.findActiveByEmail(newEmail).isPresent()) {
      throw emailInUse();
    }
  }

  /** Nothing changes until this link is confirmed, but it cancels the earlier one. */
  @Transactional
  public SecretValue createEmailChangeLink(AccountName account, String newEmail) {
    findAdminToChange(account);
    adminActionService.recordAction(
        AdminActionKind.ADMIN_EMAIL_CHANGE_REQUESTED, account.id().toString());
    return oneUseLinkService.createAdminEmailChangeLink(account, newEmail);
  }

  /** Uses up an email change link. A reset link that was sent to the old address stops working. */
  @Transactional
  public void changeEmailFromLink(AccountName account, SecretValue linkToken) {
    UsedLink link = oneUseLinkService.useLink(LinkPurpose.ADMIN_EMAIL_CHANGE, linkToken);
    if (!link.holder().equals(account.toString())) {
      throw OneUseLinkService.linkInvalid();
    }
    if (!accountEmailRepository.changeAdminEmailIfFree(account.id(), link.newEmail())) {
      throw emailInUse();
    }
    cancelLinks(account);
    adminActionService.recordOwnAction(AdminActionKind.ADMIN_EMAIL_CHANGED, account);
  }

  /**
   * Keeps the data, because audits name the Admin. An Admin whose setup is open can't manage
   * anything yet, so they don't count as the last active one (AC6). Owners stay (spec A2.7 AC28).
   */
  @Transactional
  public void removeAdmin(AccountName account) {
    List<UUID> activeAdmins = adminAccountRepository.lockActiveWithCompletedSetup();
    AdminAccount admin = findAdmin(account);
    if (admin.isOwner()) {
      throw new BusinessRuleException(ADMIN_IS_OWNER, "An owner can't be removed.");
    }
    if (activeAdmins.equals(List.of(account.id()))) {
      throw new BusinessRuleException(
          LAST_ACTIVE_ADMIN, "The last active Admin can't be removed. Add another one first.");
    }
    admin.markDeleted();
    cancelLinks(account);
    adminActionService.recordAction(AdminActionKind.ADMIN_REMOVED, account.id().toString());
  }

  /**
   * After a reset by link. Also cancels a requested email change, as the notice to the old address
   * promises.
   */
  @Transactional
  public void resetPassword(AccountName account, String passwordHash) {
    findAdmin(account).changePassword(passwordHash);
    cancelLinks(account);
    adminActionService.recordOwnAction(AdminActionKind.ADMIN_PASSWORD_RESET, account);
  }

  /** Whether the Admin was given their password, so the setup must replace it (AC2). */
  @Transactional(readOnly = true)
  public boolean needsNewPassword(AccountName account) {
    return !findAdmin(account).isPasswordChosen();
  }

  /**
   * Saves the name and password and turns on TOTP, or changes nothing if one of them is refused. So
   * an Admin with TOTP has always completed the setup (spec A2.2 AC2).
   *
   * @param passwordHash the hash of the new password in the request, or null if it has none
   */
  @Transactional
  public RecoveryCodesResponse completeSetup(
      AccountName account, CompleteAdminSetupRequest request, String passwordHash) {
    AdminAccount admin = findAdmin(account);
    if (passwordHash != null) {
      requireOtherPassword(admin, request.newPassword());
      admin.changePassword(passwordHash);
    }
    if (!admin.isPasswordChosen()) {
      throw new BusinessRuleException(PASSWORD_REQUIRED, "Choose a new password.");
    }
    admin.changeName(request.firstName(), request.lastName());
    adminActionService.recordOwnAction(AdminActionKind.ADMIN_SETUP_COMPLETED, account);
    return totpService.confirmSetup(account, request.code());
  }

  private void requireOtherPassword(AdminAccount admin, SecretValue newPassword) {
    if (passwordEncoder.matches(newPassword.value(), admin.getPasswordHash())) {
      throw new BusinessRuleException(
          PASSWORD_UNCHANGED, "Choose another password than the one you logged in with.");
    }
  }

  private AdminResponse toResponse(AdminAccount admin) {
    return adminAccountMapper.toResponse(admin, totpService.isOn(nameOf(admin)));
  }

  private void cancelLinks(AccountName account) {
    oneUseLinkService.cancelLink(LinkPurpose.ADMIN_INVITATION, account.toString());
    oneUseLinkService.cancelLink(LinkPurpose.ADMIN_EMAIL_CHANGE, account.toString());
    oneUseLinkService.cancelLink(LinkPurpose.PASSWORD_RESET, account.toString());
  }

  private static AccountName nameOf(AdminAccount admin) {
    return new AccountName(AccountKind.ADMIN, admin.getId());
  }

  private static BusinessRuleException emailInUse() {
    return new BusinessRuleException(
        UserAccountService.EMAIL_IN_USE, "An Admin already has this email address.");
  }

  /** Refuses an owner, unless they are logged in themselves (spec A2.7 AC28). */
  private AdminAccount findAdminToChange(AccountName account) {
    AdminAccount admin = findAdmin(account);
    if (admin.isOwner() && !account.equals(AccountSessions.requireCurrentAccount())) {
      throw new PermissionDeniedException("Only owners themselves can change their account.");
    }
    return admin;
  }

  private AdminAccount findAdmin(AccountName account) {
    return adminAccountRepository
        .findActiveById(account.id())
        .orElseThrow(AdminAccountService::notFound);
  }

  private static NotFoundException notFound() {
    return new NotFoundException("This Admin account doesn't exist.");
  }
}
