package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.ncm.IntegrationTest;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class EmailLimitServiceIntegrationTest extends IntegrationTest {

  private final String email = UUID.randomUUID() + "@example.com";

  private final EmailLimitService emailLimitService;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  EmailLimitServiceIntegrationTest(EmailLimitService emailLimitService, JdbcTemplate jdbcTemplate) {
    this.emailLimitService = emailLimitService;
    this.jdbcTemplate = jdbcTemplate;
  }

  /** Times are moved for every row, so each test starts without any. */
  @BeforeEach
  void deleteCounts() {
    jdbcTemplate.update("DELETE FROM email_limit");
  }

  @Test
  void AC25_theLimitsAreTheApprovedOnes() {
    assertThat(LimitedEmail.values())
        .extracting(LimitedEmail::getMaxPerHour)
        .containsExactly(3, 3, 3, 10, 3, 3, 3, 20, 10);
  }

  @ParameterizedTest
  @EnumSource
  void AC25_eachKindHasItsOwnCount(LimitedEmail kind) {
    assertThat(countAllowed(kind, 25)).isEqualTo(kind.getMaxPerHour());

    for (LimitedEmail other : LimitedEmail.values()) {
      assertThat(isAllowed(other)).isEqualTo(other != kind);
    }
  }

  @Test
  void AC25_writingTheAddressDifferentlyDoesNotHelp() {
    countAllowed(LimitedEmail.SIGN_UP, 3);

    assertThat(emailLimitService.countEmail(LimitedEmail.SIGN_UP, " " + email.toUpperCase()))
        .isEmpty();
    assertThat(emailLimitService.countEmail(LimitedEmail.SIGN_UP, "other-" + email)).isPresent();
  }

  /** A period that starts at the first email would allow all three again after 60 minutes. */
  @Test
  void AC25_noPeriodOf60MinutesHasMoreThanTheLimit() {
    assertThat(isAllowed(LimitedEmail.SIGN_UP)).isTrue();
    pass(Duration.ofMinutes(50));
    assertThat(countAllowed(LimitedEmail.SIGN_UP, 5)).isEqualTo(2);

    pass(Duration.ofMinutes(9));
    assertThat(isAllowed(LimitedEmail.SIGN_UP)).isFalse();
    pass(Duration.ofMinutes(1));
    assertThat(countAllowed(LimitedEmail.SIGN_UP, 5)).isEqualTo(1);
    pass(Duration.ofMinutes(50));
    assertThat(countAllowed(LimitedEmail.SIGN_UP, 5)).isEqualTo(2);
  }

  @Test
  void AC25_refusedRequestsDoNotExtendTheWait() {
    countAllowed(LimitedEmail.SIGN_UP, 3);
    for (int i = 0; i < 5; i++) {
      pass(Duration.ofMinutes(11));
      assertThat(isAllowed(LimitedEmail.SIGN_UP)).isFalse();
    }

    pass(Duration.ofMinutes(5));

    assertThat(isAllowed(LimitedEmail.SIGN_UP)).isTrue();
  }

  @Test
  void AC25_requestsAtTheSameTimeCannotGoOverTheLimit() {
    long allowed =
        IntStream.range(0, 40)
            .parallel()
            .filter(ignored -> isAllowed(LimitedEmail.TWO_FACTOR_CODE))
            .count();

    assertThat(allowed).isEqualTo(10);
  }

  @Test
  void AC20_onlyAFailedEmailNoLongerCounts() {
    countAllowed(LimitedEmail.SIGN_UP, 1);
    CountedEmail counted = emailLimitService.countEmail(LimitedEmail.SIGN_UP, email).orElseThrow();
    countAllowed(LimitedEmail.SIGN_UP, 1);

    assertThatIllegalStateException()
        .isThrownBy(() ->
            emailLimitService.send(
                counted,
                () -> {
                  throw new IllegalStateException("not sent");
                }));

    assertThat(countAllowed(LimitedEmail.SIGN_UP, 5)).isEqualTo(1);
  }

  @Test
  void AC20_ofTwoEmailsAtTheSameMomentOnlyTheFailedOneNoLongerCounts() {
    CountedEmail counted = emailLimitService.countEmail(LimitedEmail.SIGN_UP, email).orElseThrow();
    jdbcTemplate.update("UPDATE email_limit SET sent_at = sent_at || sent_at");

    assertThatIllegalStateException()
        .isThrownBy(() ->
            emailLimitService.send(
                counted,
                () -> {
                  throw new IllegalStateException("not sent");
                }));

    assertThat(countAllowed(LimitedEmail.SIGN_UP, 5)).isEqualTo(2);
  }

  @Test
  void AC25_storesNoAddress() {
    countAllowed(LimitedEmail.SIGN_UP, 1);

    assertThat(storedKeys()).singleElement().asString().matches("[0-9a-f]{64}");
  }

  @Test
  void AC25_theCleanupDeletesOnlyWhatNoLongerCounts() {
    countAllowed(LimitedEmail.SIGN_UP, 1);
    countAllowed(LimitedEmail.EMAIL_CHANGE, 1);
    pass(Duration.ofMinutes(60));
    countAllowed(LimitedEmail.EMAIL_CHANGE, 1);
    countAllowed(LimitedEmail.TWO_FACTOR_CODE, 1);

    emailLimitService.deleteExpiredCounts();

    assertThat(storedKeys()).hasSize(2);
  }

  private long countAllowed(LimitedEmail kind, int requests) {
    return IntStream.range(0, requests).filter(ignored -> isAllowed(kind)).count();
  }

  private boolean isAllowed(LimitedEmail kind) {
    return emailLimitService.countEmail(kind, email).isPresent();
  }

  private List<String> storedKeys() {
    return jdbcTemplate.queryForList("SELECT limit_key FROM email_limit", String.class);
  }

  private void pass(Duration time) {
    jdbcTemplate.update(
        "UPDATE email_limit SET sent_at ="
            + " ARRAY(SELECT time - make_interval(secs => ?) FROM unnest(sent_at) AS time)",
        time.toSeconds());
  }
}
