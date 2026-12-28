package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dto.SecondStepMethod;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Which kinds of 2FA an account has turned on (spec A2.2 AC12). */
@Service
@RequiredArgsConstructor
public class TwoFactorService {

  private final TotpService totpService;
  private final UserAccountRepository userAccountRepository;

  @Transactional(readOnly = true)
  public boolean isOn(AccountName account) {
    return totpService.isOn(account) || usesEmailCodes(account);
  }

  /** Never for an Admin (A2.2 AC5). */
  @Transactional(readOnly = true)
  public boolean usesEmailCodes(AccountName account) {
    return account.kind() == AccountKind.USER
        && userAccountRepository.existsByIdAndUsesEmailCodesTrue(account.id());
  }

  /** What the account can choose from at the second login step. Empty without 2FA. */
  @Transactional(readOnly = true)
  public List<SecondStepMethod> getMethods(AccountName account) {
    List<SecondStepMethod> methods = new ArrayList<>();
    if (totpService.isOn(account)) {
      methods.add(SecondStepMethod.TOTP);
      methods.add(SecondStepMethod.RECOVERY_CODE);
    }
    if (usesEmailCodes(account)) {
      methods.add(SecondStepMethod.EMAIL);
    }
    return methods;
  }
}
