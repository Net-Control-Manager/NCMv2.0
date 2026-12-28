package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dto.SecondStepMethod;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.service.adminaction.AdminActionService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Which kinds of 2FA an account has turned on, and which it may use now (spec A2.2 AC12, AC24). */
@Service
@RequiredArgsConstructor
public class TwoFactorService {

  private final TotpService totpService;
  private final RecoveryCodeService recoveryCodeService;
  private final UserAccountRepository userAccountRepository;
  private final AdminActionService adminActionService;

  @Transactional(readOnly = true)
  public boolean isOn(AccountName account) {
    return totpService.isOn(account) || usesEmailCodes(account);
  }

  /**
   * Whether email codes are turned on, even if they are refused for now. Never for an Admin (A2.2
   * AC5).
   */
  @Transactional(readOnly = true)
  public boolean usesEmailCodes(AccountName account) {
    return account.kind() == AccountKind.USER
        && userAccountRepository.existsByIdAndUsesEmailCodesTrue(account.id());
  }

  /**
   * Whether this User reset their password and hasn't logged in with their authenticator app or a
   * recovery code since (AC24). Without an app there is nothing to ask for.
   */
  @Transactional(readOnly = true)
  public boolean mustUseApp(AccountName account) {
    return account.kind() == AccountKind.USER
        && userAccountRepository.existsByIdAndMustUseAppTrue(account.id())
        && totpService.isOn(account);
  }

  /** The only answer to whether an emailed code may be sent for, or accepted at, a login step. */
  @Transactional(readOnly = true)
  public boolean acceptsEmailCodes(AccountName account) {
    return usesEmailCodes(account) && !mustUseApp(account);
  }

  /** AC24: call it in the transaction that resets the password. Only for Users. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void requireAppAfterReset(AccountName user) {
    if (totpService.isOn(user)) {
      userAccountRepository.findById(user.id()).ifPresent(UserAccount::requireApp);
    }
  }

  /** Uses up a code from the authenticator app. A right one ends {@link #mustUseApp}. */
  @Transactional
  public boolean useTotpCode(AccountName account, String code) {
    boolean isRight = totpService.useCode(account, code);
    if (isRight) {
      stopRequiringApp(account);
    }
    return isRight;
  }

  /**
   * Uses up a recovery code. A right one ends {@link #mustUseApp}. An Admin's is recorded (AC26),
   * because it changes the codes that are left and may mean that the app is lost.
   */
  @Transactional
  public boolean useRecoveryCode(AccountName account, String code) {
    boolean isRight = recoveryCodeService.useCode(account, code);
    if (isRight) {
      stopRequiringApp(account);
      recordIfAdmin(account);
    }
    return isRight;
  }

  /** What the account can choose from at the second login step. Empty without 2FA. */
  @Transactional(readOnly = true)
  public List<SecondStepMethod> getMethods(AccountName account) {
    List<SecondStepMethod> methods = new ArrayList<>();
    if (totpService.isOn(account)) {
      methods.add(SecondStepMethod.TOTP);
      methods.add(SecondStepMethod.RECOVERY_CODE);
    }
    if (acceptsEmailCodes(account)) {
      methods.add(SecondStepMethod.EMAIL);
    }
    return methods;
  }

  private void recordIfAdmin(AccountName account) {
    if (account.kind() == AccountKind.ADMIN) {
      adminActionService.recordOwnAction(AdminActionKind.ADMIN_RECOVERY_CODE_USED, account);
    }
  }

  private void stopRequiringApp(AccountName account) {
    if (account.kind() == AccountKind.USER) {
      userAccountRepository.findById(account.id()).ifPresent(UserAccount::stopRequiringApp);
    }
  }
}
