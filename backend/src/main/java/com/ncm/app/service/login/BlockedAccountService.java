package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.dao.account.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Accounts that may do nothing, even with a session that still exists. */
@Service
@RequiredArgsConstructor
public class BlockedAccountService {

  private final AdminAccountRepository adminAccountRepository;
  private final UserAccountRepository userAccountRepository;

  /** Whether the Admin was removed, or the User suspended or deleted. */
  @Transactional(readOnly = true)
  public boolean isBlocked(AccountName account) {
    return switch (account.kind()) {
      case ADMIN -> adminAccountRepository.isDeleted(account.id());
      case USER -> userAccountRepository.isSuspendedOrDeleted(account.id());
    };
  }
}
