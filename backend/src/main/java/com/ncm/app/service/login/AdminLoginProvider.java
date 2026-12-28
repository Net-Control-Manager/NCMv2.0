package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.exception.WrongPasswordException;
import com.ncm.app.model.account.AdminAccount;
import com.ncm.app.util.EmailAddresses;
import org.springframework.core.NestedRuntimeException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * The first login step of an Admin (spec A2.2 AC3). Spring Security checks the password, and takes
 * as long for an unknown address. This class adds the login pause (spec A2.1 AC14).
 */
@Component
class AdminLoginProvider implements AuthenticationProvider {

  private final LoginPauseService loginPauseService;
  private final AdminAccountRepository adminAccountRepository;
  private final DaoAuthenticationProvider passwordCheck;

  AdminLoginProvider(
      LoginPauseService loginPauseService,
      AdminAccountRepository adminAccountRepository,
      PasswordEncoder passwordEncoder) {
    this.loginPauseService = loginPauseService;
    this.adminAccountRepository = adminAccountRepository;
    this.passwordCheck = new DaoAuthenticationProvider(this::loadAdmin);
    this.passwordCheck.setPasswordEncoder(passwordEncoder);
  }

  /** Expects the caller's internet address as the details of the login. */
  @Override
  public Authentication authenticate(Authentication authentication) {
    try {
      return checkPassword(authentication);
    } catch (BadCredentialsException exception) {
      throw new WrongPasswordException();
    } catch (InternalAuthenticationServiceException | NestedRuntimeException exception) {
      // Spring Security's filters pass on only their own exceptions, and would log the message of
      // the internal one, which can quote the address.
      throw new AuthenticationServiceException("The password could not be checked", exception);
    }
  }

  @Override
  public boolean supports(Class<?> authentication) {
    return passwordCheck.supports(authentication);
  }

  /** The result holds no email or internet address, because the session table keeps it. */
  private Authentication checkPassword(Authentication login) {
    String email = login.getName();
    String address = (String) login.getDetails();
    loginPauseService.countPasswordAttempt(AccountKind.ADMIN, email, address);
    Authentication result = passwordCheck.authenticate(login);
    loginPauseService.clearPasswordAttempts(AccountKind.ADMIN, email, address);
    return UsernamePasswordAuthenticationToken.authenticated(
        result.getName(), null, result.getAuthorities());
  }

  private UserDetails loadAdmin(String email) {
    return adminAccountRepository
        .findByEmail(EmailAddresses.normalize(email))
        .map(AdminLoginProvider::toUserDetails)
        .orElseThrow(() -> new UsernameNotFoundException("No Admin has this address"));
  }

  private static UserDetails toUserDetails(AdminAccount admin) {
    return User.withUsername(new AccountName(AccountKind.ADMIN, admin.getId()).toString())
        .password(admin.getPasswordHash())
        .roles(AccountKind.ADMIN.name())
        .build();
  }
}
