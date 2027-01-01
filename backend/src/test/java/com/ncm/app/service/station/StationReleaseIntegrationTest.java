package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.license.LicenseType;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/** Releasing a Station while its first details are being saved (spec A2.5 AC7, A2.6 AC8). */
class StationReleaseIntegrationTest extends IntegrationTest {

  private enum ReleasedBy {
    USER,
    ADMIN,
    ACCOUNT_DELETION
  }

  private final MockMvc mockMvc;
  private final TestStations testStations;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private AccountName user;
  private Cookie login;
  private Cookie adminLogin;
  private long station;

  @Autowired
  StationReleaseIntegrationTest(
      MockMvc mockMvc,
      TestStations testStations,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.testStations = testStations;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void addAUserWithAStation() throws Exception {
    user = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
    login = testLogin.signIn(user);
    adminLogin =
        testLogin.signInWithCode(
            testAdmins.add(UUID.randomUUID() + "@example.com", "password-for-tests"));
    station = testStations.add("W1TST");
    testStations.claim(user, station);
  }

  @AfterEach
  void deleteEverything() {
    testStations.deleteAll();
  }

  @ParameterizedTest
  @EnumSource
  void AC7_detailsSavedJustBeforeAReleaseAreErased(ReleasedBy releasedBy) {
    assertThat(statusesInThisOrder(saveDetails(), release(releasedBy))).containsExactly(200, 204);

    assertReleasedWithoutDetails();
  }

  @ParameterizedTest
  @EnumSource
  void AC7_detailsSavedJustAfterAReleaseAreRefused(ReleasedBy releasedBy) {
    assertThat(statusesInThisOrder(release(releasedBy), saveDetails())).containsExactly(204, 404);

    assertReleasedWithoutDetails();
  }

  @Test
  void AC7_aDeactivatedStationIsProtectedToo() {
    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE id = ?", station);

    assertThat(statusesInThisOrder(release(ReleasedBy.USER), saveDetails()))
        .containsExactly(204, 404);

    assertReleasedWithoutDetails();
  }

  /** Like a claim (spec A2.6 AC1), so that the two can't wait for each other. */
  @Test
  void AC7_aDeletionOfTheAccountLocksTheOlderStationFirst() {
    long other = testStations.add("WRAA123", LicenseType.GMRS);
    testStations.claim(user, other);
    long older = Math.min(station, other);
    long newer = Math.max(station, other);

    CompletableFuture<Integer> deletion =
        transactionTemplate.execute(transaction -> {
          lock(older);
          CompletableFuture<Integer> request = send(release(ReleasedBy.ACCOUNT_DELETION));
          testStations.awaitAWaitingLock();
          jdbcTemplate.queryForList("SELECT id FROM station WHERE id = ? FOR UPDATE NOWAIT", newer);
          jdbcTemplate.queryForList(
              "SELECT id FROM user_account WHERE id = ? FOR UPDATE NOWAIT", user.id());
          return request;
        });

    assertThat(deletion.join()).isEqualTo(204);
  }

  /** Both requests wait for the Station. PostgreSQL gives it to them in the order they came. */
  private List<Integer> statusesInThisOrder(
      MockHttpServletRequestBuilder first, MockHttpServletRequestBuilder second) {
    List<CompletableFuture<Integer>> requests =
        transactionTemplate.execute(transaction -> {
          lock(station);
          CompletableFuture<Integer> firstRequest = send(first);
          testStations.awaitAWaitingLock();
          CompletableFuture<Integer> secondRequest = send(second);
          testStations.awaitWaitingLocks(2);
          return List.of(firstRequest, secondRequest);
        });
    return requests.stream().map(CompletableFuture::join).toList();
  }

  private void lock(long stationId) {
    jdbcTemplate.queryForList("SELECT id FROM station WHERE id = ? FOR UPDATE", stationId);
  }

  private CompletableFuture<Integer> send(MockHttpServletRequestBuilder request) {
    return CompletableFuture.supplyAsync(() -> {
      try {
        return mockMvc.perform(request).andReturn().getResponse().getStatus();
      } catch (Exception exception) {
        throw new IllegalStateException(exception);
      }
    });
  }

  private MockHttpServletRequestBuilder saveDetails() {
    return put("/api/v1/account/stations/" + station)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"version\": 0, \"email\": \"private@example.com\"}")
        .cookie(login)
        .with(csrfToken());
  }

  private MockHttpServletRequestBuilder release(ReleasedBy releasedBy) {
    return switch (releasedBy) {
      case USER -> delete("/api/v1/account/stations/" + station).cookie(login).with(csrfToken());
      case ADMIN ->
          delete("/api/v1/admin/users/" + user.id() + "/stations/" + station)
              .cookie(adminLogin)
              .with(csrfToken());
      case ACCOUNT_DELETION -> delete("/api/v1/account").cookie(login).with(csrfToken());
    };
  }

  private void assertReleasedWithoutDetails() {
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT id FROM user_account WHERE ham_station_id = ?", station))
        .isEmpty();
    Map<String, Object> details =
        jdbcTemplate.queryForMap(
            "SELECT changed_first_name, changed_last_name, district, email, phone_number,"
                + " credentials FROM station WHERE id = ?",
            station);
    assertThat(details.values()).containsOnlyNulls();
  }
}
