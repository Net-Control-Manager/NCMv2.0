package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.util.EmailAddresses;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stored data of User accounts. Doesn't check who is calling: the services that use it do. */
@Service
@RequiredArgsConstructor
public class UserAccountService {

  static final String EMAIL_IN_USE = "EMAIL_IN_USE";

  private final UserAccountRepository userAccountRepository;

  /**
   * Refuses the address of any User account, also a deleted one (spec A2.2 AC16). An Admin account
   * with the same address doesn't matter (AC3).
   *
   * @param phoneNumber optional, may be null
   */
  @Transactional
  public AccountName createUser(String email, String passwordHash, String phoneNumber) {
    String normalizedEmail = EmailAddresses.normalize(email);
    if (userAccountRepository.existsByEmail(normalizedEmail)) {
      throw new BusinessRuleException(EMAIL_IN_USE, "This email address already has an account.");
    }
    UserAccount user =
        userAccountRepository.save(new UserAccount(normalizedEmail, passwordHash, phoneNumber));
    return new AccountName(AccountKind.USER, user.getId());
  }
}
