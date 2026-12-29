package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestStations;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

class TemporaryStationServiceIntegrationTest extends IntegrationTest {

  private final MockMvc mockMvc;
  private final TemporaryStationService temporaryStationService;
  private final TestStations testStations;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  TemporaryStationServiceIntegrationTest(
      MockMvc mockMvc,
      TemporaryStationService temporaryStationService,
      TestStations testStations,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.temporaryStationService = temporaryStationService;
    this.testStations = testStations;
    this.jdbcTemplate = jdbcTemplate;
  }

  @AfterEach
  void deleteEverything() {
    testStations.deleteAll();
  }

  @Test
  void AC18_aFreeCallsignCreatesATemporaryStationAndSignsTheBrowserIn() throws Exception {
    Cookie browser = testStations.signInTemporarily(" capt-1 ");

    assertVisitor("STATION", browser);
    assertThat(callsigns(false)).containsExactly("CAPT-1");
    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM station", Integer.class)).isZero();
  }

  @Test
  void AC18_aCallsignThatLooksLicensedIsRefused() {
    assertThatThrownBy(() -> testStations.signInTemporarily("w1aw-eoc"))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("CALLSIGN_NOT_ALLOWED");
    assertThat(callsigns(false)).isEmpty();
  }

  @Test
  void AC19_aCallsignInUseIsRefusedAndTheBrowserStaysSignedInAsBefore() throws Exception {
    testStations.signInTemporarily("EMCOMM");
    Cookie other = testStations.signInTemporarily("CAPT1");

    assertThatThrownBy(() -> testStations.signInTemporarily("emcomm", other))
        .isInstanceOf(ConflictException.class)
        .extracting("code")
        .isEqualTo("CALLSIGN_IN_USE");

    assertVisitor("STATION", other);
    assertThat(callsigns(false)).containsExactlyInAnyOrder("EMCOMM", "CAPT1");
  }

  @Test
  void AC19_onlyOneOfTwoSimultaneousRequestsGetsTheCallsign() throws Exception {
    CyclicBarrier start = new CyclicBarrier(2);
    Callable<Boolean> request =
        () -> {
          start.await();
          try {
            testStations.signInTemporarily("EMCOMM");
            return true;
          } catch (ConflictException exception) {
            return false;
          }
        };

    try (ExecutorService browsers = Executors.newFixedThreadPool(2)) {
      for (int round = 0; round < 10; round++) {
        Future<Boolean> first = browsers.submit(request);
        Future<Boolean> second = browsers.submit(request);

        assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(true, false);
        testStations.deleteAll();
      }
    }
  }

  @Test
  void AC19_theDatabaseRefusesASecondActiveOne() {
    testStations.signInTemporarily("EMCOMM");

    assertThatThrownBy(() ->
            jdbcTemplate.update(
                "INSERT INTO temporary_station (id, callsign, created_at)"
                    + " VALUES (gen_random_uuid(), 'EMCOMM', now())"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void AC20_itEndsExactlySevenDaysAfterItWasCreatedAlsoWithoutTheCleanup() throws Exception {
    Cookie browser = testStations.signInTemporarily("EMCOMM");

    age(Duration.ofDays(7).minusMinutes(1));
    assertVisitor("STATION", browser);

    age(Duration.ofDays(7));
    assertVisitor("GUEST", browser);
    assertThat(callsigns(false)).as("not cleaned up yet").containsExactly("EMCOMM");
  }

  @Test
  void AC20_theCallsignOfAnExpiredStationIsFreeAlsoWithoutTheCleanup() throws Exception {
    Cookie first = testStations.signInTemporarily("EMCOMM");
    age(Duration.ofDays(7));

    Cookie second = testStations.signInTemporarily("EMCOMM");

    assertVisitor("GUEST", first);
    assertVisitor("STATION", second);
    assertThat(callsigns(true)).containsExactly("EMCOMM");
    assertThat(callsigns(false)).containsExactly("EMCOMM");
  }

  @Test
  void AC20_theCleanupEndsOnlyExpiredStations() throws Exception {
    testStations.signInTemporarily("EMCOMM");
    age(Duration.ofDays(7));
    Cookie current = testStations.signInTemporarily("CAPT1");
    Cookie licensed = testStations.signIn("W1TST");

    temporaryStationService.endExpiredStations();

    assertThat(callsigns(true)).containsExactly("EMCOMM");
    assertVisitor("STATION", current);
    assertVisitor("STATION", licensed);
    assertThat(countTokens()).isEqualTo(2);
  }

  @Test
  void AC20_signingOutMarksItDeletedAndFreesTheCallsign() throws Exception {
    Cookie browser = testStations.signInTemporarily("EMCOMM");

    mockMvc
        .perform(post("/api/v1/station/sign-out").cookie(browser).with(csrfToken()))
        .andExpect(status().isNoContent());

    assertVisitor("GUEST", browser);
    assertThat(callsigns(true)).containsExactly("EMCOMM");
    assertThat(countTokens()).isZero();
    assertVisitor("STATION", testStations.signInTemporarily("EMCOMM"));
  }

  @Test
  void AC20_signingInAsAnotherStationEndsIt() {
    Cookie browser = testStations.signInTemporarily("EMCOMM");

    testStations.signIn("W1TST", browser);

    assertThat(callsigns(true)).containsExactly("EMCOMM");
    assertThat(countTokens()).isEqualTo(1);
  }

  @Test
  void AC20_theSameBrowserCanStartAgainWithTheSameCallsign() throws Exception {
    Cookie browser = testStations.signInTemporarily("EMCOMM");

    Cookie again = testStations.signInTemporarily("EMCOMM", browser);

    assertVisitor("GUEST", browser);
    assertVisitor("STATION", again);
  }

  @Test
  void aTokenBelongsToExactlyOneStation() {
    assertThatThrownBy(() ->
            jdbcTemplate.update(
                "INSERT INTO station_token (id, token_hash, created_at, last_used_at)"
                    + " VALUES (gen_random_uuid(), 'x', now(), now())"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  /** With the clock of the app, because the one of the database may be a little ahead. */
  private void age(Duration age) {
    jdbcTemplate.update(
        "UPDATE temporary_station SET created_at = ? WHERE NOT is_deleted",
        Timestamp.from(Instant.now().minus(age)));
  }

  private List<String> callsigns(boolean isDeleted) {
    return jdbcTemplate.queryForList(
        "SELECT callsign FROM temporary_station WHERE is_deleted = ?", String.class, isDeleted);
  }

  private int countTokens() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM station_token", Integer.class);
  }

  private void assertVisitor(String visitor, Cookie browser) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(browser))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }
}
