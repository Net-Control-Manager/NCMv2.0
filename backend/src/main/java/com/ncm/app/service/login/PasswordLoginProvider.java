package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.exception.WrongPasswordException;
import com.ncm.app.util.EmailAddresses;
import java.util.Optional;
import java.util.UUID;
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

/**
 * The first login step of one kind of account (spec A2.2 AC3). Spring Security checks the password,
 * and takes as long for an unknown address. This class adds the login pause (spec A2.1 AC14).
 */
abstract class PasswordLoginProvider implements AuthenticationProvider {

  private final AccountKind kind;
  private final LoginPauseService loginPauseService;
  private final DaoAuthenticationProvider passwordCheck;

  PasswordLoginProvider(
      AccountKind kind, LoginPauseService loginPauseService, PasswordEncoder passwordEncoder) {
    this.kind = kind;
    this.loginPauseService = loginPauseService;
    this.passwordCheck = new DaoAuthenticationProvider(this::loadAccount);
    this.passwordCheck.setPasswordEncoder(passwordEncoder);
  }

  /**
   * Finds an account that may log in. An account that may not is left out, so it gets the same
   * answer as an unknown address.
   *
   * @param email as {@code EmailAddresses.normalize} writes it
   */
  abstract Optional<UserDetails> findAccount(String email);

  final UserDetails toUserDetails(UUID id, String passwordHash) {
    return User.withUsername(new AccountName(kind, id).toString())
        .password(passwordHash)
        .roles(kind.name())
        .build();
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
    loginPauseService.countPasswordAttempt(kind, email, address);
    Authentication result = passwordCheck.authenticate(login);
    loginPauseService.clearPasswordAttempts(kind, email, address);
    return UsernamePasswordAuthenticationToken.authenticated(
        result.getName(), null, result.getAuthorities());
  }

  private UserDetails loadAccount(String email) {
    return findAccount(EmailAddresses.normalize(email))
        .orElseThrow(() -> new UsernameNotFoundException("No account has this address"));
  }
}
