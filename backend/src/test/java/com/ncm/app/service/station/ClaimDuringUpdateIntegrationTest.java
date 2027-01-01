package com.ncm.app.service.station;

import static com.ncm.TestLicenses.amateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestLicenses;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.license.License;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A claim and the weekly update change the same Station at the same moment (spec A3.1 AC8). The
 * test locks the Station's sign-in, which both want to delete. So both are in the middle of their
 * transactions when it lets go, and the one that came first gets the sign-in first.
 */
class ClaimDuringUpdateIntegrationTest extends IntegrationTest {

  private static final long OLD = 5;
  private static final long NEW = 7;
  private static final long NEWEST = 9;

  private final StationRecordService stationRecordService;
  private final ClaimRecordService claimRecordService;
  private final TestStations testStations;
  private final TestLicenses testLicenses;
  private final TestUsers testUsers;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private AccountName user;

  @Autowired
  ClaimDuringUpdateIntegrationTest(
      StationRecordService stationRecordService,
      ClaimRecordService claimRecordService,
      TestStations testStations,
      TestLicenses testLicenses,
      TestUsers testUsers,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.stationRecordService = stationRecordService;
    this.claimRecordService = claimRecordService;
    this.testStations = testStations;
    this.testLicenses = testLicenses;
    this.testUsers = testUsers;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void addStationsAndUser() {
    user = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
    addStation(amateur(OLD, "W1OLD"));
    addStation(amateur(NEW, "W1NEW"));
  }

  @AfterEach
  void deleteEverything() {
    testStations.deleteAll();
    testLicenses.deleteAll();
  }

  @Test
  void AC8_aStationThatEndsDuringItsClaimRefusesTheClaimWithoutADatabaseError() {
    testStations.signIn("W1NEW");

    Overlap overlap =
        runAtOnce(
            () -> stationRecordService.deactivateStation(NEW),
            () -> claimRecordService.linkStation(user, NEW));

    assertThatCode(overlap.first()::join).doesNotThrowAnyException();
    assertThatThrownBy(overlap.second()::join).hasCauseInstanceOf(ConflictException.class);
    assertThat(isDeactivated(NEW)).isTrue();
    assertThat(isClaimed(NEW)).isFalse();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  @Test
  void AC8_aStationThatIsClaimedJustBeforeItEndsStaysClaimed() {
    testStations.signIn("W1NEW");

    Overlap overlap =
        runAtOnce(
            () -> claimRecordService.linkStation(user, NEW),
            () -> stationRecordService.deactivateStation(NEW));

    assertBothSucceed(overlap);
    assertThat(isDeactivated(NEW)).isTrue();
    assertThat(isClaimed(NEW)).isTrue();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  /** The claim replaces the older Station, which the update is giving a changed callsign. */
  @Test
  void AC8_anOlderStationBecomesActiveWhileAClaimReplacesIt() {
    testStations.signIn("W1OLD");
    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE id = ?", OLD);
    testLicenses.save(amateur(NEW, "W1NEW"), "W1OLD");

    Overlap overlap =
        runAtOnce(
            () -> stationRecordService.findOrActivateStation(amateur(OLD, "W1CHG")),
            () -> claimRecordService.linkStation(user, NEW));

    assertBothSucceed(overlap);
    assertThat(isClaimed(NEW)).isTrue();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  /** Both change the new Station itself: the claim moves the User's details to it. */
  @Test
  void AC8_aChangedLicenseIsCopiedAlthoughAClaimChangesTheStationToo() {
    assertCopiedDuringClaim(() -> stationRecordService.updateDetails(amateur(NEW, "W1NEW")));
  }

  /** The same for a changed address. */
  @Test
  void AC8_aChangedAddressIsCopiedAlthoughAClaimChangesTheStationToo() {
    assertCopiedDuringClaim(() ->
        stationRecordService.updateDetailsAndLocation(amateur(NEW, "W1NEW"), LocationDto.UNKNOWN));
  }

  /** The Station lost its callsign to another one, which the update activates. */
  @Test
  void AC8_anEarlierHolderThatEndsDuringItsClaimRefusesTheClaimWithoutADatabaseError() {
    testStations.signIn("W1NEW");
    addEndedStation(NEWEST);

    Overlap overlap =
        runAtOnce(
            () -> stationRecordService.findOrActivateStation(amateur(NEWEST, "W1NEW")),
            () -> claimRecordService.linkStation(user, NEW));

    assertThatCode(overlap.first()::join).doesNotThrowAnyException();
    assertThatThrownBy(overlap.second()::join).hasCauseInstanceOf(ConflictException.class);
    assertThat(isClaimed(NEW)).isFalse();
    assertHasCallsignOfEarlierHolder();
  }

  /** The claim changes the earlier holder, because it moves the User's details to it. */
  @Test
  void AC8_anEarlierHolderThatIsClaimedJustBeforeItEndsStaysClaimed() {
    prepareClaimThatMovesDetails();
    addEndedStation(NEWEST);

    Overlap overlap =
        runAtOnce(
            () -> claimRecordService.linkStation(user, NEW),
            () -> stationRecordService.findOrActivateStation(amateur(NEWEST, "W1NEW")));

    assertBothSucceed(overlap);
    assertThat(isClaimed(NEW)).isTrue();
    assertHasCallsignOfEarlierHolder();
  }

  private void assertCopiedDuringClaim(Runnable update) {
    prepareClaimThatMovesDetails();
    jdbcTemplate.update("UPDATE station SET city = 'Oldville' WHERE id = ?", NEW);

    Overlap overlap = runAtOnce(() -> claimRecordService.linkStation(user, NEW), update);

    assertBothSucceed(overlap);
    assertThat(jdbcTemplate.queryForMap("SELECT city, credentials FROM station WHERE id = ?", NEW))
        .containsEntry("city", "Lee's Summit")
        .containsEntry("credentials", "EMT");
  }

  /** A claim of the new Station then also changes that Station. */
  private void prepareClaimThatMovesDetails() {
    testStations.claim(user, OLD);
    jdbcTemplate.update("UPDATE station SET credentials = 'EMT' WHERE id = ?", OLD);
    testLicenses.save(amateur(NEW, "W1NEW"), "W1OLD");
    testStations.signIn("W1NEW");
  }

  private void addEndedStation(long id) {
    addStation(amateur(id, "W1END"));
    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE id = ?", id);
  }

  private void assertHasCallsignOfEarlierHolder() {
    assertThat(isDeactivated(NEW)).isTrue();
    assertThat(testStations.stationId("W1NEW")).isEqualTo(NEWEST);
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  private record Overlap(CompletableFuture<Void> first, CompletableFuture<Void> second) {}

  /** The second one starts when the first one already waits. */
  private Overlap runAtOnce(Runnable first, Runnable second) {
    return transactionTemplate.execute(transaction -> {
      jdbcTemplate.queryForList("SELECT id FROM station_token FOR UPDATE");
      CompletableFuture<Void> firstRun = CompletableFuture.runAsync(first);
      testStations.awaitAWaitingLock();
      CompletableFuture<Void> secondRun = CompletableFuture.runAsync(second);
      testStations.awaitWaitingLocks(2);
      return new Overlap(firstRun, secondRun);
    });
  }

  private static void assertBothSucceed(Overlap overlap) {
    assertThatCode(overlap.first()::join).doesNotThrowAnyException();
    assertThatCode(overlap.second()::join).doesNotThrowAnyException();
  }

  /** Active, like after a sign-in with its callsign. */
  private void addStation(License license) {
    testLicenses.save(license);
    stationRecordService.createStation(license, LocationDto.UNKNOWN);
  }

  private boolean isDeactivated(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT is_deactivated FROM station WHERE id = ?", Boolean.class, id);
  }

  private boolean isClaimed(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT EXISTS (SELECT FROM user_account WHERE id = ? AND ham_station_id = ?)",
        Boolean.class,
        user.id(),
        id);
  }
}
