package com.ncm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.util.Throwables.getStackTrace;

import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.model.account.UserAccount;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * PostgreSQL adds the refused values to its errors. They can be an address or a phone number, and
 * libraries log such errors, so no connection of NCM may pass them on (ARCHITECTURE §8).
 */
@ExtendWith(OutputCaptureExtension.class)
class DatabaseErrorIntegrationTest extends IntegrationTest {

  private static final String INCOMPLETE_ACCOUNT =
      "INSERT INTO user_account (id, email, version) VALUES (gen_random_uuid(), ?, null)";

  /** A value that nothing else logs. */
  private final String email = UUID.randomUUID() + "@example.com";

  private final UserAccountRepository userAccountRepository;
  private final TestStations testStations;
  private final ConfigDatabase configDatabase;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  @Autowired
  DatabaseErrorIntegrationTest(
      UserAccountRepository userAccountRepository,
      TestStations testStations,
      ConfigDatabase configDatabase,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.userAccountRepository = userAccountRepository;
    this.testStations = testStations;
    this.configDatabase = configDatabase;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @Test
  void anAddressThatIsSavedTwiceAtTheSameMomentIsNotLogged(CapturedOutput log) {
    CompletableFuture<Throwable> second =
        transactionTemplate.execute(transaction -> {
          saveAccount();
          CompletableFuture<Throwable> refused =
              CompletableFuture.supplyAsync(() ->
                  catchThrowableOfType(DataIntegrityViolationException.class, this::saveAccount));
          testStations.awaitAWaitingLock();
          return refused;
        });

    assertThat(second.join())
        .cause()
        .isInstanceOfSatisfying(
            ConstraintViolationException.class,
            violation ->
                assertThat(violation.getConstraintName()).isEqualTo("user_account_email_key"));
    assertThat(second.join()).satisfies(this::hidesTheAddress);
    assertThat(log.getAll()).contains("\"user_account_email_key\"").doesNotContain(email);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        INCOMPLETE_ACCOUNT,
        "INSERT INTO station (id, callsign, license_type, country, date_created, license_hash,"
            + " address_hash, version) VALUES (1, 'W1TST', ?, 'US', now(), '', '', 0)"
      })
  void aRefusedRowIsNotInTheError(String statement) {
    assertThatThrownBy(() -> jdbcTemplate.update(statement, email))
        .isInstanceOf(DataIntegrityViolationException.class)
        .satisfies(this::hidesTheAddress);
  }

  @Test
  void aRefusedRowOfABatchIsNotInTheError() {
    assertThatThrownBy(() ->
            jdbcTemplate.batchUpdate(INCOMPLETE_ACCOUNT, List.<Object[]>of(new Object[] {email})))
        .isInstanceOf(DataIntegrityViolationException.class)
        .satisfies(this::hidesTheAddress);
  }

  @Test
  void noConnectionOfNcmPassesOnTheDetailsOfAnError() {
    String statement = "DO $$ BEGIN RAISE EXCEPTION 'refused' USING DETAIL = 'a detail'; END $$";

    assertThat(
            Stream.of(
                JdbcClient.create(jdbcTemplate),
                configDatabase.jdbcClient(),
                JdbcClient.create(ncmFlyway().getConfiguration().getDataSource()),
                JdbcClient.create(configFlyway().getConfiguration().getDataSource())))
        .allSatisfy(connection ->
            assertThatThrownBy(() -> connection.sql(statement).update())
                .rootCause()
                .hasMessageContaining("refused")
                .hasMessageNotContaining("a detail"));
  }

  private void saveAccount() {
    userAccountRepository.saveAndFlush(new UserAccount(email, "hash", null));
  }

  private void hidesTheAddress(Throwable error) {
    assertThat(error).hasStackTraceContaining("ERROR: ");
    assertThat(getStackTrace(error)).doesNotContain(email);
  }
}
