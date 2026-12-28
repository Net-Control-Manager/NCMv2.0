package com.ncm.app.service.adminaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.AdminActionKind;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

class AdminActionServiceIntegrationTest extends IntegrationTest {

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
  private final UUID subjectId = UUID.randomUUID();

  private final AdminActionService adminActionService;
  private final TestAdminActions testAdminActions;
  private final TransactionTemplate transactionTemplate;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  AdminActionServiceIntegrationTest(
      AdminActionService adminActionService,
      TestAdminActions testAdminActions,
      TransactionTemplate transactionTemplate,
      JdbcTemplate jdbcTemplate) {
    this.adminActionService = adminActionService;
    this.testAdminActions = testAdminActions;
    this.transactionTemplate = transactionTemplate;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void AC26_aRecordNamesTheLoggedInAdmin() {
    recordAs(admin);

    assertThat(testAdminActions.on(subjectId))
        .containsExactly(TestAdminActions.by(admin, "USER_SUSPENDED"));
  }

  /** Otherwise a User's ID would be stored as if it were an Admin's. */
  @Test
  void AC26_aUserIsNeverRecordedAsAnAdmin() {
    assertThatIllegalStateException()
        .isThrownBy(() -> recordAs(new AccountName(AccountKind.USER, UUID.randomUUID())));

    assertThat(testAdminActions.on(subjectId)).isEmpty();
  }

  /** So a record can't be saved apart from its action. */
  @Test
  void AC26_aRecordNeedsTheTransactionOfItsAction() {
    assertThatExceptionOfType(IllegalTransactionStateException.class)
        .isThrownBy(
            () -> adminActionService.recordOwnAction(AdminActionKind.ADMIN_SETUP_COMPLETED, admin));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "UPDATE admin_action SET admin_id = subject_id",
        "DELETE FROM admin_action",
        "TRUNCATE admin_action"
      })
  void AC26_recordsCanNotBeChangedOrDeleted(String sql) {
    recordAs(admin);

    assertThatThrownBy(() -> jdbcTemplate.update(sql))
        .rootCause()
        .hasMessageContaining("permission denied for table admin_action");
  }

  @Test
  void AC26_theDatabaseRefusesARecordWithoutAnAdmin() {
    assertThatThrownBy(() ->
            jdbcTemplate.update(
                "INSERT INTO admin_action (kind, subject_id, happened_at)"
                    + " VALUES ('USER_SUSPENDED', ?, now())",
                subjectId))
        .rootCause()
        .hasMessageContaining("admin_action_admin_id_check");
  }

  /** A new column must be looked at: no personal data and no secrets. */
  @Test
  void AC26_aRecordHoldsOnlyIdsTheKindAndTheTime() {
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns"
                    + " WHERE table_name = 'admin_action'",
                String.class))
        .containsExactlyInAnyOrder("id", "kind", "admin_id", "subject_id", "happened_at");
  }

  private void recordAs(AccountName account) {
    TestLogin.callAs(
        account,
        () ->
            transactionTemplate.execute(status -> {
              adminActionService.recordAction(AdminActionKind.USER_SUSPENDED, subjectId);
              return subjectId;
            }));
  }
}
