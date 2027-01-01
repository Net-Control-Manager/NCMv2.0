package com.ncm;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.account.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Adds and changes User accounts for tests. */
@Component
@RequiredArgsConstructor
public class TestUsers {

  private final UserAccountService userAccountService;
  private final PasswordEncoder passwordEncoder;
  private final JdbcTemplate jdbcTemplate;

  public AccountName add(String email, String password) {
    return userAccountService.createUser(email, passwordEncoder.encode(password), null);
  }

  public void suspend(AccountName user) {
    jdbcTemplate.update("UPDATE user_account SET is_suspended = true WHERE id = ?", user.id());
  }

  public void delete(AccountName user) {
    jdbcTemplate.update("UPDATE user_account SET is_deleted = true WHERE id = ?", user.id());
  }

  public void restore(AccountName user) {
    jdbcTemplate.update("UPDATE user_account SET is_deleted = false WHERE id = ?", user.id());
  }
}
