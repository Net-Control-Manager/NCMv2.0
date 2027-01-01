package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.AccountEmailRepository;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.dto.account.SignUpAddressStatus;
import com.ncm.app.dto.account.UsedLink;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.login.EmailCodeService;
import com.ncm.app.service.station.ClaimRecordService;
import com.ncm.app.util.EmailAddresses;
import com.ncm.app.util.PhoneNumbers;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stored data of User accounts. Doesn't check who is calling: the services that use it do. */
@Service
@RequiredArgsConstructor
public class UserAccountService {

  static final String EMAIL_IN_USE = "EMAIL_IN_USE";

  private final UserAccountRepository userAccountRepository;
  private final AccountEmailRepository accountEmailRepository;
  private final UserAccountMapper userAccountMapper;
  private final OneUseLinkService oneUseLinkService;
  private final EmailCodeService emailCodeService;
  private final AdminActionService adminActionService;
  private final ClaimRecordService claimRecordService;
  private final UserListService userListService;

  @Transactional(readOnly = true)
  public SignUpAddressStatus getSignUpStatus(String email) {
    return userAccountRepository
        .findByEmail(EmailAddresses.normalize(email))
        .map(user -> user.isDeleted() ? SignUpAddressStatus.DELETED : SignUpAddressStatus.IN_USE)
        .orElse(SignUpAddressStatus.FREE);
  }

  /**
   * Uses up a sign-up link and creates the account for the address it was sent to (AC9). Several
   * links for one address can work at once, but only the first one used creates an account.
   */
  @Transactional
  public AccountName createUserFromLink(
      SecretValue linkToken, String passwordHash, String phoneNumber) {
    String email = oneUseLinkService.useLink(LinkPurpose.SIGN_UP, linkToken).holder();
    return createUser(email, passwordHash, phoneNumber);
  }

  /**
   * Refuses the address of any User account, also a deleted one (spec A2.2 AC16). An Admin account
   * with the same address doesn't matter (AC3).
   *
   * @param phoneNumber optional, may be null
   */
  @Transactional
  public AccountName createUser(String email, String passwordHash, String phoneNumber) {
    UserAccount user =
        new UserAccount(
            EmailAddresses.normalize(email), passwordHash, PhoneNumbers.normalize(phoneNumber));
    if (userAccountRepository.insertIfAddressIsFree(user) == 0) {
      throw emailInUse();
    }
    return new AccountName(AccountKind.USER, user.getId());
  }

  @Transactional(readOnly = true)
  public String getEmail(AccountName account) {
    return findUser(account).getEmail();
  }

  /** Leaves out suspended and deleted Users, like the login (AC11). */
  @Transactional(readOnly = true)
  public Optional<AccountName> findActiveUser(String email) {
    return userAccountRepository
        .findActiveByEmail(EmailAddresses.normalize(email))
        .map(user -> new AccountName(AccountKind.USER, user.getId()));
  }

  /**
   * The User who has claimed the Station with this callsign. Leaves out the same Users.
   *
   * @param callsign as {@code Callsigns.normalize} writes it
   */
  @Transactional(readOnly = true)
  public Optional<AccountName> findActiveUserWithCallsign(String callsign) {
    return userAccountRepository
        .findActiveByCallsign(callsign)
        .map(user -> new AccountName(AccountKind.USER, user.getId()));
  }

  @Transactional(readOnly = true)
  public AccountResponse getAccount(AccountName account) {
    return userAccountMapper.toResponse(findUser(account));
  }

  /**
   * AC14.
   *
   * @param phoneNumber null removes the number
   */
  @Transactional
  public AccountResponse changePhoneNumber(AccountName account, String phoneNumber) {
    UserAccount user = findUser(account);
    user.changePhoneNumber(PhoneNumbers.normalize(phoneNumber));
    adminActionService.recordIfImpersonated(ImpersonatedChange.PHONE_NUMBER);
    return userAccountMapper.toResponse(user);
  }

  /** AC18. */
  @Transactional
  public AccountResponse changeDarkMode(AccountName account, boolean isDarkMode) {
    UserAccount user = findUser(account);
    user.changeDarkMode(isDarkMode);
    adminActionService.recordIfImpersonated(ImpersonatedChange.NIGHT_MODE);
    return userAccountMapper.toResponse(user);
  }

  /**
   * Also cancels a requested email change, as the notice to the old address promises: someone who
   * knew the old password may have asked for it. An open reset link stops working too.
   */
  @Transactional
  public void changePassword(AccountName account, String passwordHash) {
    findUser(account).changePassword(passwordHash);
    cancelLinks(account);
  }

  /**
   * Uses up an email change link and gives the account its new address (AC15). The address is
   * checked again, because someone may have signed up with it after the request. Reset links and
   * codes that were sent to the old address stop working.
   */
  @Transactional
  public void changeEmailFromLink(AccountName account, SecretValue linkToken) {
    UsedLink link = oneUseLinkService.useLink(LinkPurpose.EMAIL_CHANGE, linkToken);
    if (!link.holder().equals(account.toString())) {
      throw OneUseLinkService.linkInvalid();
    }
    if (!accountEmailRepository.changeUserEmailIfFree(account.id(), link.newEmail())) {
      throw emailInUse();
    }
    cancelLinksAndCode(account);
  }

  /**
   * AC16: keeps the account's data, also the 2FA settings, so a restored account is as safe as
   * before. Only its Stations are released (spec A2.5 AC7).
   */
  @Transactional
  public void deleteUser(AccountName account) {
    claimRecordService.releaseAllStations(account);
    findUser(account).markDeleted();
    cancelLinksAndCode(account);
  }

  @Transactional
  public UserResponse suspendUser(AccountName account) {
    UserAccount user = findUser(account);
    user.suspend();
    cancelLinksAndCode(account);
    adminActionService.recordAction(AdminActionKind.USER_SUSPENDED, account.id().toString());
    return userListService.getUser(user);
  }

  @Transactional
  public UserResponse unsuspendUser(AccountName account) {
    UserAccount user = findUser(account);
    user.unsuspend();
    adminActionService.recordAction(AdminActionKind.USER_UNSUSPENDED, account.id().toString());
    return userListService.getUser(user);
  }

  /** The 2FA settings were kept, so they protect the account again. */
  @Transactional
  public UserResponse restoreUser(AccountName account) {
    UserAccount user = findUser(account);
    user.restore();
    adminActionService.recordAction(AdminActionKind.USER_RESTORED, account.id().toString());
    return userListService.getUser(user);
  }

  /** Only after a right code from an email to this User's address (AC12). */
  @Transactional
  public void turnOnEmailCodes(AccountName account) {
    findUser(account).turnOnEmailCodes();
  }

  @Transactional
  public void turnOffEmailCodes(AccountName account) {
    findUser(account).turnOffEmailCodes();
    emailCodeService.cancelCode(account);
  }

  private void cancelLinksAndCode(AccountName account) {
    cancelLinks(account);
    emailCodeService.cancelCode(account);
  }

  private void cancelLinks(AccountName account) {
    oneUseLinkService.cancelLink(LinkPurpose.EMAIL_CHANGE, account.toString());
    oneUseLinkService.cancelLink(LinkPurpose.PASSWORD_RESET, account.toString());
  }

  static BusinessRuleException emailInUse() {
    return new BusinessRuleException(EMAIL_IN_USE, "This email address already has an account.");
  }

  private UserAccount findUser(AccountName account) {
    return userAccountRepository
        .findById(account.id())
        .orElseThrow(() -> new NotFoundException("This User account doesn't exist."));
  }
}
