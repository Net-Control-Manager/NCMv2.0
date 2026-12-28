package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.dao.account.AdminAccountRepository;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** The first login step of an Admin. Never finds a User (spec A2.2 AC3). */
@Component
class AdminLoginProvider extends PasswordLoginProvider {

  private final AdminAccountRepository adminAccountRepository;

  AdminLoginProvider(
      LoginPauseService loginPauseService,
      AdminAccountRepository adminAccountRepository,
      PasswordEncoder passwordEncoder) {
    super(AccountKind.ADMIN, loginPauseService, passwordEncoder);
    this.adminAccountRepository = adminAccountRepository;
  }

  @Override
  Optional<UserDetails> findAccount(String email) {
    return adminAccountRepository
        .findByEmail(email)
        .map(admin -> toUserDetails(admin.getId(), admin.getPasswordHash()));
  }
}
