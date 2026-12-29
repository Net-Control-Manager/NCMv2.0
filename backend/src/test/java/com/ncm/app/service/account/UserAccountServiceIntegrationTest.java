package com.ncm.app.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.exception.BusinessRuleException;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class UserAccountServiceIntegrationTest extends IntegrationTest {

  private static final String HASH = "{test}not-a-real-hash";

  private final String email = UUID.randomUUID() + "@example.com";

  private final UserAccountService service;
  private final TestAdmins testAdmins;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  UserAccountServiceIntegrationTest(
      UserAccountService service, TestAdmins testAdmins, JdbcTemplate jdbcTemplate) {
    this.service = service;
    this.testAdmins = testAdmins;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void createsAnActiveUserWithANormalizedEmail() {
    AccountName account = service.createUser(" " + email.toUpperCase(), HASH, "402-555-0100");

    assertThat(account.kind()).isEqualTo(AccountKind.USER);
    Map<String, Object> stored =
        jdbcTemplate.queryForMap("SELECT * FROM user_account WHERE id = ?", account.id());
    assertThat(stored)
        .containsEntry("email", email)
        .containsEntry("password_hash", HASH)
        .containsEntry("phone_number", "+1 402-555-0100")
        .containsEntry("is_suspended", false)
        .containsEntry("is_deleted", false);
  }

  @Test
  void AC3_anAdminMayHaveTheSameEmail() {
    testAdmins.add(email, UUID.randomUUID().toString());

    assertThat(service.createUser(email, HASH, null).kind()).isEqualTo(AccountKind.USER);
  }

  @Test
  void AC16_theAddressOfADeletedAccountIsRefusedToo() {
    AccountName account = service.createUser(email, HASH, null);
    assertRefused();

    jdbcTemplate.update("UPDATE user_account SET is_deleted = true WHERE id = ?", account.id());
    assertRefused();
  }

  private void assertRefused() {
    assertThatThrownBy(() -> service.createUser(email, HASH, null))
        .isInstanceOfSatisfying(
            BusinessRuleException.class,
            exception -> assertThat(exception.getCode()).isEqualTo("EMAIL_IN_USE"));
  }
}
