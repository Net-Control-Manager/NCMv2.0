package com.ncm.app.service.account;

import com.ncm.app.config.security.FirstAdminSettings;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.account.AdminAccount;
import com.ncm.app.service.login.NewPasswordService;
import com.ncm.app.util.EmailAddresses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Creates the Admin who adds all others (spec A2.2 AC1). */
@Slf4j
@Service
@RequiredArgsConstructor
public class FirstAdminService {

  private final FirstAdminSettings firstAdminSettings;
  private final AdminAccountRepository adminAccountRepository;
  private final NewPasswordService newPasswordService;

  /** Not in a transaction, because the password check asks an external service. */
  public void createIfNoAdminExists() {
    if (adminAccountRepository.count() > 0) {
      return;
    }
    firstAdminSettings.requireRealValues();
    String email = EmailAddresses.normalize(firstAdminSettings.email());
    adminAccountRepository.save(new AdminAccount(email, hashInitialPassword()));
    log.info(
        "Created the first Admin. Remove NCM_FIRST_ADMIN_EMAIL and NCM_FIRST_ADMIN_PASSWORD from"
            + " the settings file.");
  }

  private String hashInitialPassword() {
    try {
      return newPasswordService.hashNewPassword(new SecretValue(firstAdminSettings.password()));
    } catch (BusinessRuleException exception) {
      throw new IllegalStateException(
          "NCM_FIRST_ADMIN_PASSWORD can't be used. " + exception.getMessage(), exception);
    }
  }
}
