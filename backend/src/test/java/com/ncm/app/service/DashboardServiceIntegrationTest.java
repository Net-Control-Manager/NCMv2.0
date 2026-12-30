package com.ncm.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestSystemErrors;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.DashboardResponse;
import com.ncm.app.dto.ExternalServiceKeyName;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

/** The dashboard (spec A2.7 AC19). Users and emails of other tests stay, so it compares numbers. */
class DashboardServiceIntegrationTest extends IntegrationTest {

  private static final String DASHBOARD = "/api/v1/admin/dashboard";
  private static final AccountName ADMIN = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final JsonMapper jsonMapper;
  private final TestLogin testLogin;
  private final TestUsers testUsers;
  private final TestStations testStations;
  private final TestSystemErrors testSystemErrors;
  private final TestGeocoding testGeocoding;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  DashboardServiceIntegrationTest(
      MockMvc mockMvc,
      JsonMapper jsonMapper,
      TestLogin testLogin,
      TestUsers testUsers,
      TestStations testStations,
      TestSystemErrors testSystemErrors,
      TestGeocoding testGeocoding,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.jsonMapper = jsonMapper;
    this.testLogin = testLogin;
    this.testUsers = testUsers;
    this.testStations = testStations;
    this.testSystemErrors = testSystemErrors;
    this.testGeocoding = testGeocoding;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  @AfterEach
  void deleteEverything() {
    testStations.deleteAll();
    testSystemErrors.deleteAll();
    testGeocoding.removeKeys();
    jdbcTemplate.update("DELETE FROM fcc_license_import");
  }

  @Test
  void AC19_usersAreCountedWithoutDeletedOnesAndNewOnesApart() throws Exception {
    DashboardResponse before = dashboard();
    newUser();
    AccountName old = newUser();
    jdbcTemplate.update(
        "UPDATE user_account SET created_at = now() - interval '8 days' WHERE id = ?", old.id());
    AccountName unknown = newUser();
    jdbcTemplate.update("UPDATE user_account SET created_at = NULL WHERE id = ?", unknown.id());
    testUsers.delete(newUser());

    assertThat(dashboard().users()).isEqualTo(before.users() + 3);
    assertThat(dashboard().newUsers()).isEqualTo(before.newUsers() + 1);
  }

  @Test
  void AC19_onlyActiveStationsAndWorkingSignInsCount() throws Exception {
    long old = testStations.add("W1OLD");
    long ended = testStations.add("W1END");
    testStations.add("W1NEW");
    testStations.signIn("W1NEW");
    testStations.signInTemporarily("EMCOMM");
    testStations.signInTemporarily("EXPIRED");
    jdbcTemplate.update(
        "UPDATE station SET date_created = now() - interval '8 days' WHERE id = ?", old);
    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE id = ?", ended);
    jdbcTemplate.update(
        "UPDATE temporary_station SET created_at = now() - interval '7 days'"
            + " WHERE callsign = 'EXPIRED'");

    DashboardResponse dashboard = dashboard();

    assertThat(dashboard.activeStations()).isEqualTo(3);
    assertThat(dashboard.newActiveStations()).isEqualTo(2);
    assertThat(dashboard.stationsWithoutLocation()).isEqualTo(2);
    assertThat(dashboard.stationSignIns()).isEqualTo(2);
    assertThat(dashboard.newStationSignIns()).isEqualTo(2);
  }

  @Test
  void AC19_emailsOfTheLast7DaysAreCounted() throws Exception {
    DashboardResponse before = dashboard();
    addEmail("SENT", 0);
    addEmail("FAILED", 6);
    addEmail("FAILED", 8);
    addEmail("PENDING", 0);

    assertThat(dashboard().emailsSent()).isEqualTo(before.emailsSent() + 1);
    assertThat(dashboard().emailsFailed()).isEqualTo(before.emailsFailed() + 1);
  }

  @Test
  void AC19_openErrorsAreCounted() throws Exception {
    addError("one", "NULL");
    addError("two", "now()");

    assertThat(dashboard().openErrors()).isEqualTo(1);
  }

  @Test
  void AC19_missingKeysAreNamed() throws Exception {
    assertThat(dashboard().missingKeys())
        .contains(ExternalServiceKeyName.TOMTOM_API_KEY, ExternalServiceKeyName.WHAT3WORDS_API_KEY);

    testGeocoding.setKeys();

    assertThat(dashboard().missingKeys())
        .doesNotContain(
            ExternalServiceKeyName.TOMTOM_API_KEY, ExternalServiceKeyName.WHAT3WORDS_API_KEY);
  }

  @Test
  void AC19_theDateOfTheFccsFilesIsShownOnceThereIsOne() throws Exception {
    assertThat(dashboard().amateurFileDate()).isNull();
    jdbcTemplate.update(
        "INSERT INTO fcc_license_import (license_type, file_date, imported_at)"
            + " VALUES ('AMATEUR', '2026-12-27T12:00:00Z', now())");

    assertThat(dashboard().amateurFileDate()).isEqualTo("2026-12-27T12:00:00Z");
    assertThat(dashboard().gmrsFileDate()).isNull();
  }

  @Test
  void AC3_onlyAnAdminSeesIt() throws Exception {
    mockMvc
        .perform(get(DASHBOARD).cookie(testLogin.signIn(newUser())))
        .andExpect(status().isForbidden());
  }

  private DashboardResponse dashboard() throws Exception {
    String json =
        mockMvc
            .perform(get(DASHBOARD).cookie(testLogin.signInWithCode(ADMIN)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return jsonMapper.readValue(json, DashboardResponse.class);
  }

  private AccountName newUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private void addEmail(String status, int daysAgo) {
    jdbcTemplate.update(
        """
        INSERT INTO email_log
          (id, created_at, status, status_changed_at, sender, to_addresses, cc_addresses,
           bcc_addresses, subject)
        VALUES (?, now() - ? * interval '1 day', ?, now(), 'a@example.com', '{}', '{}', '{}', 'x')
        """,
        UUID.randomUUID(),
        daysAgo,
        status);
  }

  private void addError(String subject, String solvedAt) {
    jdbcTemplate.update(
        "INSERT INTO system_error (kind, subject, detail, first_at, last_at, solved_at)"
            + " VALUES ('LICENSE_UNUSABLE', ?, 'x', now(), now(), "
            + solvedAt
            + ")",
        subject);
  }
}
