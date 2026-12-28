package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.dao.account.UserAccountRepository;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** The first login step of a User. Never finds an Admin (spec A2.2 AC3, AC4). */
@Component
class UserLoginProvider extends PasswordLoginProvider {

  private final UserAccountRepository userAccountRepository;

  UserLoginProvider(
      LoginPauseService loginPauseService,
      UserAccountRepository userAccountRepository,
      PasswordEncoder passwordEncoder) {
    super(AccountKind.USER, loginPauseService, passwordEncoder);
    this.userAccountRepository = userAccountRepository;
  }

  /** Leaves out suspended and deleted accounts (spec A2.2 AC11). */
  @Override
  Optional<UserDetails> findAccount(String email) {
    return userAccountRepository
        .findActiveByEmail(email)
        .map(user -> toUserDetails(user.getId(), user.getPasswordHash()));
  }
}
