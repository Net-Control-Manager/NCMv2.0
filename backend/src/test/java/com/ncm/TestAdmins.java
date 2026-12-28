package com.ncm;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Adds Admin accounts for tests. */
@Component
@RequiredArgsConstructor
public class TestAdmins {

  private final JdbcTemplate jdbcTemplate;
  private final PasswordEncoder passwordEncoder;

  public AccountName add(String email, String password) {
    UUID id = UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO admin_account (id, email, password_hash) VALUES (?, ?, ?)",
        id,
        email,
        passwordEncoder.encode(password));
    return new AccountName(AccountKind.ADMIN, id);
  }
}
