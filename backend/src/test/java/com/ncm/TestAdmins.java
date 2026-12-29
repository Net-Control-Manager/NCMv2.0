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

  /** An Admin who can log in. The authenticator app is made up, so no code works. */
  public AccountName addWithCompletedSetup(String email, String password) {
    AccountName admin = add(email, password);
    jdbcTemplate.update(
        "INSERT INTO totp_secret (account_name, is_active, nonce, ciphertext)"
            + " VALUES (?, true, '', '')",
        admin.toString());
    return admin;
  }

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
