package com.ncm.app.service.adminaction;

import static com.ncm.CsrfToken.csrfToken;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The records can't be deleted, so each test looks only for its own Admin. */
class AdminActionLogServiceIntegrationTest extends IntegrationTest {

  private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
  private static final String USER_ID = UUID.randomUUID().toString();

  private final String email = UUID.randomUUID() + "@example.com";
  private final String name = "Ada Lovelace, " + email;

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestAdmins testAdmins;
  private final JdbcTemplate jdbcTemplate;
  private final ConfigDatabase configDatabase;

  private AccountName admin;
  private Cookie cookie;

  @Autowired
  AdminActionLogServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestAdmins testAdmins,
      JdbcTemplate jdbcTemplate,
      ConfigDatabase configDatabase) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testAdmins = testAdmins;
    this.jdbcTemplate = jdbcTemplate;
    this.configDatabase = configDatabase;
  }

  /** Every second action is a change to a service key, in the other database. */
  @BeforeEach
  void addAnAdminWhoDidSomething() throws Exception {
    admin = testAdmins.add(email, "irrelevant");
    jdbcTemplate.update(
        "UPDATE admin_account SET first_name = 'Ada', last_name = 'Lovelace' WHERE id = ?",
        admin.id());
    cookie = testLogin.signInWithCode(admin);
    recordAction("USER_SUSPENDED", USER_ID, 1);
    recordKeyChange("TOMTOM_API_KEY", 2);
    recordAction("ADMIN_DETAILS_CHANGED", admin.id().toString(), 3);
    recordKeyChange("SMTP2GO_API_KEY", 4);
  }

  @Test
  void AC24_actionsAndKeyChangesAreOneListWithTheAdminsName() throws Exception {
    search(cookie, email.toUpperCase(), "?sort=happenedAt,desc")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(4))
        .andExpect(jsonPath("$.content[*].admin", everyItem(is(name))))
        .andExpect(
            jsonPath(
                "$.content[*].action",
                contains(
                    "Service key changed",
                    "Admin's details changed",
                    "Service key changed",
                    "User suspended")))
        .andExpect(
            jsonPath(
                "$.content[*].subject",
                contains("SMTP2GO_API_KEY", name, "TOMTOM_API_KEY", USER_ID)))
        .andExpect(jsonPath("$.content[0].happenedAt").value("2026-01-01T00:00:04Z"));
  }

  @Test
  void AC24_noActionIsOnTwoPagesOrOnNone() throws Exception {
    search(cookie, email, "?sort=happenedAt,asc&size=3")
        .andExpect(jsonPath("$.content[*].subject", contains(USER_ID, "TOMTOM_API_KEY", name)));
    search(cookie, email, "?sort=happenedAt,asc&size=3&page=1")
        .andExpect(jsonPath("$.content[*].subject", contains("SMTP2GO_API_KEY")))
        .andExpect(jsonPath("$.page.totalElements").value(4));
  }

  @Test
  void AC24_actionsAreFoundByTheirNameToo() throws Exception {
    search(cookie, "service KEY changed", "")
        .andExpect(jsonPath("$.content[*].action", everyItem(is("Service key changed"))))
        .andExpect(jsonPath("$.content[0]").exists());
    search(cookie, UUID.randomUUID().toString(), "")
        .andExpect(jsonPath("$.page.totalElements").value(0));
  }

  @Test
  void AC24_aRemovedAdminKeepsTheName() throws Exception {
    jdbcTemplate.update("UPDATE admin_account SET is_deleted = true WHERE id = ?", admin.id());
    Cookie other = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, UUID.randomUUID()));

    search(other, email, "")
        .andExpect(jsonPath("$.content[*].admin", everyItem(is(name))))
        .andExpect(jsonPath("$.page.totalElements").value(4));
  }

  @ParameterizedTest
  @EnumSource(AccountKind.class)
  void AC3_onlyAdminsWithTheirCodeSeeTheActions(AccountKind kind) throws Exception {
    AccountName account = new AccountName(kind, UUID.randomUUID());
    Cookie caller =
        kind == AccountKind.ADMIN ? testLogin.signIn(account) : testLogin.signInWithCode(account);

    search(caller, "", "").andExpect(status().isForbidden());
  }

  private void recordAction(String kind, String subjectId, int second) {
    jdbcTemplate.update(
        "INSERT INTO admin_action (kind, admin_id, subject_id, happened_at) VALUES (?, ?, ?, ?)",
        kind,
        admin.id(),
        subjectId,
        Timestamp.from(START.plusSeconds(second)));
  }

  private void recordKeyChange(String keyName, int second) {
    configDatabase
        .jdbcClient()
        .sql(
            "INSERT INTO external_service_key_change (key_name, changed_at, admin_id)"
                + " VALUES (?, ?, ?)")
        .params(keyName, Timestamp.from(START.plusSeconds(second)), admin.id())
        .update();
  }

  private ResultActions search(Cookie caller, String text, String query) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/admin-actions/search" + query)
            .cookie(caller)
            .with(csrfToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"text\": \"" + text + "\"}"));
  }
}
