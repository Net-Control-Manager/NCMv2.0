package com.ncm.app.service.login;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.exception.WrongPasswordException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserLoginProviderTest {

  private final UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
  private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

  /** Hashing takes nearly all the time of a login, so a refusal without it would stand out. */
  @Test
  void AC11_anAccountThatIsNotFoundTakesAsLongAsAWrongPassword() {
    when(passwordEncoder.encode(any())).thenReturn("hash-to-compare-with");
    when(userAccountRepository.findActiveByEmail("a@example.com")).thenReturn(Optional.empty());
    UserLoginProvider provider =
        new UserLoginProvider(
            mock(LoginPauseService.class), userAccountRepository, passwordEncoder);

    assertThatExceptionOfType(WrongPasswordException.class)
        .isThrownBy(() ->
            provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("a@example.com", "typed")));

    verify(passwordEncoder).matches(eq("typed"), eq("hash-to-compare-with"));
  }
}
