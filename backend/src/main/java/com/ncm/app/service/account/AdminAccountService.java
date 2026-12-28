package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.account.AdminAccount;
import com.ncm.app.service.login.TotpService;
import com.ncm.app.util.EmailAddresses;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stored data of Admin accounts. Doesn't check who is calling: the services that use it do. */
@Service
@RequiredArgsConstructor
public class AdminAccountService {

  static final String PASSWORD_UNCHANGED = "PASSWORD_UNCHANGED";

  private final AdminAccountRepository adminAccountRepository;
  private final TotpService totpService;
  private final PasswordEncoder passwordEncoder;

  @Transactional(readOnly = true)
  public String getEmail(AccountName account) {
    return findAdmin(account).getEmail();
  }

  /** An Admin with TOTP has completed the setup: see {@link #completeSetup}. */
  @Transactional(readOnly = true)
  public Optional<AccountName> findAdminWithCompletedSetup(String email) {
    return adminAccountRepository
        .findByEmail(EmailAddresses.normalize(email))
        .map(admin -> new AccountName(AccountKind.ADMIN, admin.getId()))
        .filter(totpService::isOn);
  }

  @Transactional
  public void changePassword(AccountName account, String passwordHash) {
    findAdmin(account).changePassword(passwordHash);
  }

  /**
   * Saves the name and password and turns on TOTP, or changes nothing if one of them is refused. So
   * an Admin with TOTP has always completed the setup (spec A2.2 AC2).
   *
   * @param passwordHash the hash of the new password in the request
   */
  @Transactional
  public RecoveryCodesResponse completeSetup(
      AccountName account, CompleteAdminSetupRequest request, String passwordHash) {
    AdminAccount admin = findAdmin(account);
    requireOtherPassword(admin, request.newPassword());
    admin.completeSetup(request.firstName(), request.lastName(), passwordHash);
    return totpService.confirmSetup(account, request.code());
  }

  private void requireOtherPassword(AdminAccount admin, SecretValue newPassword) {
    if (passwordEncoder.matches(newPassword.value(), admin.getPasswordHash())) {
      throw new BusinessRuleException(
          PASSWORD_UNCHANGED, "Choose another password than the one you logged in with.");
    }
  }

  private AdminAccount findAdmin(AccountName account) {
    return adminAccountRepository
        .findById(account.id())
        .orElseThrow(() -> new NotFoundException("This Admin account doesn't exist."));
  }
}
