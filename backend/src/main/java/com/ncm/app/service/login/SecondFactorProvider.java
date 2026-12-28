package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.LoginFactor;
import com.ncm.app.config.security.SecondFactorToken;
import com.ncm.app.exception.WrongCodeException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.NestedRuntimeException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Checks the code of the second login step, for Spring Security (spec A2.1 AC13, AC15). */
@Component
@RequiredArgsConstructor
class SecondFactorProvider implements AuthenticationProvider {

  private final LoginPauseService loginPauseService;
  private final TotpService totpService;
  private final RecoveryCodeService recoveryCodeService;

  /**
   * The result holds only the code factor. Spring Security adds it to what the session already has.
   */
  @Override
  public Authentication authenticate(Authentication authentication) {
    SecondFactorToken token = (SecondFactorToken) authentication;
    try {
      requireRightCode(token);
    } catch (NestedRuntimeException | IllegalStateException exception) {
      // Spring Security's filters pass on only their own exceptions, for example not a database's.
      throw new AuthenticationServiceException("The code could not be checked", exception);
    }
    return UsernamePasswordAuthenticationToken.authenticated(
        token.getName(), null, List.of(LoginFactor.CODE.grantedNow()));
  }

  @Override
  public boolean supports(Class<?> authentication) {
    return SecondFactorToken.class.isAssignableFrom(authentication);
  }

  private void requireRightCode(SecondFactorToken token) {
    AccountName account = AccountName.parse(token.getName());
    loginPauseService.countCodeAttempt(account);
    if (!useCode(account, token)) {
      throw new WrongCodeException();
    }
    loginPauseService.clearCodeAttempts(account);
  }

  private boolean useCode(AccountName account, SecondFactorToken token) {
    return switch (token.getMethod()) {
      case TOTP -> totpService.useCode(account, token.getCredentials());
      case RECOVERY_CODE -> recoveryCodeService.useCode(account, token.getCredentials());
    };
  }
}
