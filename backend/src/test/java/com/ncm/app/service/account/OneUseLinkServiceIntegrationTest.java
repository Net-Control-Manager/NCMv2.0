package com.ncm.app.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.ncm.IntegrationTest;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.UsedLink;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.util.Sha256;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/** Spec A2.2 §3.2, the table of codes and links. */
class OneUseLinkServiceIntegrationTest extends IntegrationTest {

  private static final int REQUESTS_AT_ONCE = 8;

  private final String holder = "user:" + UUID.randomUUID();

  private final OneUseLinkService service;
  private final TransactionTemplate transactionTemplate;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  OneUseLinkServiceIntegrationTest(
      OneUseLinkService service,
      TransactionTemplate transactionTemplate,
      JdbcTemplate jdbcTemplate) {
    this.service = service;
    this.transactionTemplate = transactionTemplate;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void aLinkStartsWithTheConfiguredDomainAndHasARandomTokenAfterTheHash() {
    String link = service.createLink(LinkPurpose.PASSWORD_RESET, holder).value();

    assertThat(link)
        .matches("https://ncm\\.example\\.com/password-reset/confirm#[0-9a-f]{64}")
        .isNotEqualTo(service.createLink(LinkPurpose.PASSWORD_RESET, holder).value());
  }

  @Test
  void onlyTheHashOfTheTokenIsStored() {
    String token = tokenOf(service.createLink(LinkPurpose.PASSWORD_RESET, holder)).value();

    String storedRow =
        jdbcTemplate.queryForObject(
            "SELECT link::text FROM one_use_link link WHERE holder = ?", String.class, holder);
    assertThat(storedRow).contains(Sha256.hexOf(token)).doesNotContain(token);
  }

  @ParameterizedTest
  @EnumSource(
      mode = EnumSource.Mode.EXCLUDE,
      names = {"EMAIL_CHANGE", "ADMIN_EMAIL_CHANGE"})
  void aLinkWorksOnce(LinkPurpose purpose) {
    SecretValue token = tokenOf(service.createLink(purpose, holder));

    assertThat(use(purpose, token)).isEqualTo(new UsedLink(holder, null));
    assertInvalid(purpose, token);
  }

  @Test
  void anEmailChangeLinkKeepsTheNewAddress() {
    SecretValue token = tokenOf(service.createEmailChangeLink(holder, "new@example.com"));

    assertThat(use(LinkPurpose.EMAIL_CHANGE, token))
        .isEqualTo(new UsedLink(holder, "new@example.com"));
    assertInvalid(LinkPurpose.EMAIL_CHANGE, token);
  }

  @Test
  void aLinkUsedManyTimesAtOnceWorksOnce() throws Exception {
    SecretValue token = tokenOf(service.createLink(LinkPurpose.PASSWORD_RESET, holder));

    List<Boolean> results = runAtOnce(() -> isAccepted(LinkPurpose.PASSWORD_RESET, token));

    assertThat(results).containsOnlyOnce(true);
  }

  @Test
  void aFailedChangeDoesNotUseUpTheLink() {
    SecretValue token = tokenOf(service.createLink(LinkPurpose.SIGN_UP, holder));

    transactionTemplate.executeWithoutResult(status -> {
      service.useLink(LinkPurpose.SIGN_UP, token);
      status.setRollbackOnly();
    });

    assertThat(use(LinkPurpose.SIGN_UP, token).holder()).isEqualTo(holder);
  }

  @Test
  void aLinkCannotBeUsedOutsideTheTransactionOfItsChange() {
    SecretValue token = tokenOf(service.createLink(LinkPurpose.SIGN_UP, holder));

    assertThatExceptionOfType(IllegalTransactionStateException.class)
        .isThrownBy(() -> service.useLink(LinkPurpose.SIGN_UP, token));
  }

  @Test
  void aLinkForSomethingElseIsRefusedAndStaysUsable() {
    SecretValue token = tokenOf(service.createLink(LinkPurpose.SIGN_UP, holder));

    assertInvalid(LinkPurpose.PASSWORD_RESET, token);
    assertThat(use(LinkPurpose.SIGN_UP, token).holder()).isEqualTo(holder);
  }

  @ParameterizedTest
  @CsvSource({"SIGN_UP, 1440", "PASSWORD_RESET, 15", "ADMIN_INVITATION, 1440"})
  void aLinkWorksOnlyForItsLifetime(LinkPurpose purpose, int minutes) {
    SecretValue token = tokenOf(service.createLink(purpose, holder));
    assertThat(storedExpiry())
        .isCloseTo(Instant.now().plus(Duration.ofMinutes(minutes)), within(1, ChronoUnit.MINUTES));

    expireLinks();

    assertInvalid(purpose, token);
  }

  @Test
  void anEmailChangeLinkWorksFor24Hours() {
    service.createEmailChangeLink(holder, "new@example.com");

    assertThat(storedExpiry())
        .isCloseTo(Instant.now().plus(Duration.ofHours(24)), within(1, ChronoUnit.MINUTES));
  }

  @Test
  void AC13_aNewPasswordResetLinkCancelsTheOldOne() {
    SecretValue oldToken = tokenOf(service.createLink(LinkPurpose.PASSWORD_RESET, holder));
    SecretValue newToken = tokenOf(service.createLink(LinkPurpose.PASSWORD_RESET, holder));

    assertInvalid(LinkPurpose.PASSWORD_RESET, oldToken);
    assertThat(use(LinkPurpose.PASSWORD_RESET, newToken).holder()).isEqualTo(holder);
  }

  @Test
  void AC13_resetLinksAskedForAtOnceLeaveOnlyOneThatWorks() throws Exception {
    List<SecretValue> links =
        runAtOnce(() -> service.createLink(LinkPurpose.PASSWORD_RESET, holder));

    assertThat(links.stream().filter(link -> isAccepted(LinkPurpose.PASSWORD_RESET, tokenOf(link))))
        .hasSize(1);
  }

  @Test
  void AC13_aResetLinkOfAnotherAccountStaysUsable() {
    SecretValue token = tokenOf(service.createLink(LinkPurpose.PASSWORD_RESET, holder));

    service.createLink(LinkPurpose.PASSWORD_RESET, "admin:" + UUID.randomUUID());

    assertThat(use(LinkPurpose.PASSWORD_RESET, token).holder()).isEqualTo(holder);
  }

  @Test
  void aNewEmailChangeLinkCancelsTheOldOne() {
    SecretValue oldToken = tokenOf(service.createEmailChangeLink(holder, "typo@example.com"));
    service.createEmailChangeLink(holder, "new@example.com");

    assertInvalid(LinkPurpose.EMAIL_CHANGE, oldToken);
  }

  @Test
  void AC9_anotherSignUpRequestDoesNotCancelTheFirstLink() {
    SecretValue firstToken = tokenOf(service.createLink(LinkPurpose.SIGN_UP, holder));
    service.createLink(LinkPurpose.SIGN_UP, holder);

    assertThat(use(LinkPurpose.SIGN_UP, firstToken).holder()).isEqualTo(holder);
  }

  @Test
  void theCleanupDeletesOnlyExpiredLinks() {
    service.createLink(LinkPurpose.SIGN_UP, holder);
    expireLinks();
    SecretValue workingToken = tokenOf(service.createLink(LinkPurpose.SIGN_UP, holder));

    service.deleteExpiredLinks();

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT token_hash FROM one_use_link WHERE holder = ?", String.class, holder))
        .containsExactly(Sha256.hexOf(workingToken.value()));
  }

  private UsedLink use(LinkPurpose purpose, SecretValue token) {
    return transactionTemplate.execute(status -> service.useLink(purpose, token));
  }

  private boolean isAccepted(LinkPurpose purpose, SecretValue token) {
    try {
      use(purpose, token);
      return true;
    } catch (BusinessRuleException exception) {
      return false;
    }
  }

  private void assertInvalid(LinkPurpose purpose, SecretValue token) {
    assertThatThrownBy(() -> use(purpose, token))
        .asInstanceOf(InstanceOfAssertFactories.type(BusinessRuleException.class))
        .extracting(BusinessRuleException::getCode)
        .isEqualTo("LINK_INVALID");
  }

  private void expireLinks() {
    jdbcTemplate.update(
        "UPDATE one_use_link SET expires_at = ? WHERE holder = ?",
        Timestamp.from(Instant.now()),
        holder);
  }

  private Instant storedExpiry() {
    return jdbcTemplate
        .queryForObject(
            "SELECT expires_at FROM one_use_link WHERE holder = ?", Timestamp.class, holder)
        .toInstant();
  }

  private static SecretValue tokenOf(SecretValue link) {
    return new SecretValue(link.value().split("#")[1]);
  }

  private static <T> List<T> runAtOnce(Callable<T> action) throws Exception {
    try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS_AT_ONCE)) {
      List<Future<T>> results =
          executor.invokeAll(Stream.generate(() -> action).limit(REQUESTS_AT_ONCE).toList());
      return results.stream().map(Future::resultNow).toList();
    }
  }
}
