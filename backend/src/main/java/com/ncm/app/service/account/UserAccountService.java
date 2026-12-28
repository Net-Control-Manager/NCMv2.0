package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.SignUpAddressStatus;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.util.EmailAddresses;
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
  private final OneUseLinkService oneUseLinkService;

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
    UserAccount user = new UserAccount(EmailAddresses.normalize(email), passwordHash, phoneNumber);
    if (userAccountRepository.insertIfAddressIsFree(user) == 0) {
      throw new BusinessRuleException(EMAIL_IN_USE, "This email address already has an account.");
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
   * Also cancels a requested email change, as the notice to the old address promises: someone who
   * knew the old password may have asked for it.
   */
  @Transactional
  public void changePassword(AccountName account, String passwordHash) {
    findUser(account).changePassword(passwordHash);
    oneUseLinkService.cancelLink(LinkPurpose.EMAIL_CHANGE, account.toString());
  }

  /** Only after a right code from an email to this User's address (AC12). */
  @Transactional
  public void turnOnEmailCodes(AccountName account) {
    findUser(account).turnOnEmailCodes();
  }

  private UserAccount findUser(AccountName account) {
    return userAccountRepository
        .findById(account.id())
        .orElseThrow(() -> new NotFoundException("This User account doesn't exist."));
  }
}
