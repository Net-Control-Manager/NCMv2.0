package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestLicenses.amateur;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.station.StationResponse;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** A User edits their own Stations (spec A2.6 AC5 to AC8). */
@ExtendWith(OutputCaptureExtension.class)
class StationDetailsServiceIntegrationTest extends IntegrationTest {

  private static final long OWN = 5;
  private static final String ALL_DETAILS =
      """
      {"version": %d, "changedFirstName": " Bob ", "changedLastName": "Tester", "district": "D5",
       "email": "Station@Example.com", "phoneNumber": "402-555-0100", "credentials": "EMT, ICS-100"}
      """;

  private final MockMvc mockMvc;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final StationImportService stationImportService;
  private final StationSyncService stationSyncService;
  private final JdbcTemplate jdbcTemplate;
  private Cookie login;

  @Autowired
  StationDetailsServiceIntegrationTest(
      MockMvc mockMvc,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestUsers testUsers,
      TestLogin testLogin,
      StationImportService stationImportService,
      StationSyncService stationSyncService,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.stationImportService = stationImportService;
    this.stationSyncService = stationSyncService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addOwnStation() throws Exception {
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testLicenses.save(amateur(OWN, "W1TST"));
    stationImportService.importStation("W1TST");
    AccountName user = addUser();
    testStations.claim(user, OWN);
    login = testLogin.signIn(user);
  }

  @AfterEach
  void deleteEverything() {
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
  }

  @Test
  void AC5_aUserReadsAndChangesTheirStation() throws Exception {
    getDetails(login, OWN)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.callsign").value("W1TST"))
        .andExpect(jsonPath("$.licenseFirstName").value("Robin"))
        .andExpect(jsonPath("$.changedFirstName").doesNotExist());

    change(login, OWN, ALL_DETAILS.formatted(version()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(version()));

    getDetails(login, OWN)
        .andExpect(jsonPath("$.licenseFirstName").value("Robin"))
        .andExpect(jsonPath("$.changedFirstName").value("Bob"))
        .andExpect(jsonPath("$.changedLastName").value("Tester"))
        .andExpect(jsonPath("$.district").value("D5"))
        .andExpect(jsonPath("$.email").value("station@example.com"))
        .andExpect(jsonPath("$.phoneNumber").value("+1 402-555-0100"))
        .andExpect(jsonPath("$.credentials").value("EMT, ICS-100"));
  }

  @Test
  void AC5_theStationOfSomeoneElseIsAnsweredLikeAMissingOne() throws Exception {
    long foreign = testStations.add("W1ABC");
    testStations.claim(addUser(), foreign);
    long unclaimed = testStations.add("W1XYZ");

    String missing = answersAbout(999);

    assertThat(missing).startsWith("404").contains("You have no such Station.");
    assertThat(answersAbout(foreign)).isEqualTo(missing);
    assertThat(answersAbout(unclaimed)).isEqualTo(missing);
    assertThat(detailsOf(foreign).values()).containsOnlyNulls();
  }

  @Test
  void AC5_onlyALoggedInUserReachesDetails() throws Exception {
    long signedIn = testStations.add("W1ABC");
    Cookie station = testStations.signIn("W1ABC");
    Cookie admin = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, UUID.randomUUID()));

    getDetails(station, signedIn).andExpect(status().isUnauthorized());
    change(station, signedIn, "{\"version\": 0}").andExpect(status().isUnauthorized());
    getDetails(admin, OWN).andExpect(status().isForbidden());
    change(admin, OWN, "{\"version\": 0}").andExpect(status().isForbidden());
  }

  @Test
  void AC6_contactDetailsAreIndependentOfTheAccountAndCanBeRemoved() throws Exception {
    List<Map<String, Object>> accounts = accountContacts();
    change(login, OWN, ALL_DETAILS.formatted(version())).andExpect(status().isOk());
    assertThat(accountContacts()).isEqualTo(accounts);

    change(
            login,
            OWN,
            """
            {"version": %d, "email": "", "credentials": "  ", "district": ""}\
            """
                .formatted(version()))
        .andExpect(status().isOk());

    assertThat(detailsOf(OWN).values()).containsOnlyNulls();
  }

  @Test
  void AC7_aChangedNameSurvivesTheWeeklyUpdateUntilItIsEmptied() throws Exception {
    change(login, OWN, ALL_DETAILS.formatted(version())).andExpect(status().isOk());
    jdbcTemplate.update("UPDATE amateur_license SET first_name = 'Alex' WHERE fcc_id = ?", OWN);

    stationSyncService.syncStations();

    assertShownName("Bob", "Tester");
    getDetails(login, OWN).andExpect(jsonPath("$.licenseFirstName").value("Alex"));

    change(login, OWN, "{\"version\": " + version() + ", \"changedFirstName\": \"\"}")
        .andExpect(status().isOk());
    assertShownName("Alex", "Example");
  }

  @Test
  void AC8_aChangeOfAnOlderVersionIsRefused() throws Exception {
    long opened = version();
    change(login, OWN, ALL_DETAILS.formatted(opened)).andExpect(status().isOk());

    change(login, OWN, "{\"version\": " + opened + "}")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));

    assertThat(detailsOf(OWN)).containsEntry("credentials", "EMT, ICS-100");
  }

  @Test
  void AC8_ofTwoChangesAtTheSameMomentOnlyOneIsSaved() {
    String body = ALL_DETAILS.formatted(version());

    List<CompletableFuture<Integer>> changes =
        Stream.generate(() -> CompletableFuture.supplyAsync(() -> statusOfChange(body)))
            .limit(2)
            .toList();

    assertThat(changes.stream().map(CompletableFuture::join)).containsExactlyInAnyOrder(200, 409);
  }

  @Test
  void personalDetailsAreNeverLogged(CapturedOutput log) throws Exception {
    change(login, OWN, ALL_DETAILS.formatted(version())).andExpect(status().isOk());
    change(login, OWN, ALL_DETAILS.formatted(99)).andExpect(status().isConflict());
    change(login, OWN, "{\"version\": 0, \"email\": \"not-valid-address\"}")
        .andExpect(status().isBadRequest());

    assertThat(log.getAll())
        .doesNotContainIgnoringCase("station@example", "555-0100", "ICS-100", "not-valid-address");
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private ResultActions getDetails(Cookie cookie, long id) throws Exception {
    return mockMvc.perform(get("/api/v1/account/stations/" + id).cookie(cookie));
  }

  private ResultActions change(Cookie cookie, long id, String body) throws Exception {
    MockHttpServletRequestBuilder request =
        put("/api/v1/account/stations/" + id)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body)
            .cookie(cookie)
            .with(csrfToken());
    return mockMvc.perform(request);
  }

  private int statusOfChange(String body) {
    try {
      return change(login, OWN, body).andReturn().getResponse().getStatus();
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  /** The status and code of reading and changing it. */
  private String answersAbout(long id) throws Exception {
    return answerOf(getDetails(login, id)) + answerOf(change(login, id, ALL_DETAILS.formatted(0)));
  }

  private static String answerOf(ResultActions answer) throws Exception {
    MockHttpServletResponse response = answer.andReturn().getResponse();
    return response.getStatus() + JsonPath.<String>read(response.getContentAsString(), "$.detail");
  }

  private void assertShownName(String firstName, String lastName) {
    StationResponse station = stationImportService.importStation("W1TST");
    assertThat(station.firstName()).isEqualTo(firstName);
    assertThat(station.lastName()).isEqualTo(lastName);
  }

  private long version() {
    return jdbcTemplate.queryForObject("SELECT version FROM station WHERE id = ?", Long.class, OWN);
  }

  private Map<String, Object> detailsOf(long id) {
    return jdbcTemplate.queryForMap(
        "SELECT changed_first_name, changed_last_name, district, email, phone_number, credentials"
            + " FROM station WHERE id = ?",
        id);
  }

  private List<Map<String, Object>> accountContacts() {
    return jdbcTemplate.queryForList("SELECT id, email, phone_number FROM user_account");
  }
}
