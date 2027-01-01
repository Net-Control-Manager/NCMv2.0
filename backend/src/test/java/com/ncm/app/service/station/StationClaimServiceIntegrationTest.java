package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestLicenses.amateur;
import static com.ncm.TestLicenses.gmrs;
import static com.ncm.TestLicenses.license;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.account.UserAccountService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(OutputCaptureExtension.class)
class StationClaimServiceIntegrationTest extends IntegrationTest {

  private static final String STATIONS = "/api/v1/account/stations";
  private static final String ADDRESS = "220 SE Green St";
  private static final String WRONG_ADDRESS = "1 Wrong St";
  private static final String NOT_VERIFIED = "CLAIM_NOT_VERIFIED";
  private static final long HAM = 5;
  private static final long GMRS = 6;

  private final MockMvc mockMvc;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final UserAccountService userAccountService;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private AccountName user;
  private Cookie login;

  @Autowired
  StationClaimServiceIntegrationTest(
      MockMvc mockMvc,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestUsers testUsers,
      TestLogin testLogin,
      UserAccountService userAccountService,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.mockMvc = mockMvc;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.userAccountService = userAccountService;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void addLicensesAndUser() throws Exception {
    jdbcTemplate.update("DELETE FROM login_attempt");
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    testLicenses.save(amateur(HAM, "W1TST"));
    testLicenses.save(gmrs(GMRS, "WRAA001"));
    user = addUser();
    login = testLogin.signIn(user);
  }

  @AfterEach
  void deleteEverything() {
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
    jdbcTemplate.update("DELETE FROM login_attempt");
  }

  @Test
  void AC1_aHamAndAGmrsStationAreCreatedAndLinked() throws Exception {
    claim("WRAA001", ADDRESS).andExpect(status().isCreated());
    claim(" w1tst ", "220 s.e. green st.")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.callsign").value("W1TST"))
        .andExpect(jsonPath("$.kind").value("HAM"));

    getStations()
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].callsign").value("W1TST"))
        .andExpect(jsonPath("$[1].callsign").value("WRAA001"))
        .andExpect(jsonPath("$[1].kind").value("GMRS"));
    assertThat(
            jdbcTemplate.queryForMap(
                "SELECT ham_station_id, gmrs_station_id FROM user_account WHERE id = ?", user.id()))
        .containsEntry("ham_station_id", HAM)
        .containsEntry("gmrs_station_id", GMRS);
  }

  @Test
  void AC1_claimingOnesOwnStationAgainChangesNothing() throws Exception {
    claimed("W1TST");

    claim("W1TST", ADDRESS).andExpect(status().isCreated());
    getStations().andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void AC2_aLicenseWithOnlyAPoBoxIsClaimedWithThePoBox() throws Exception {
    testLicenses.save(license(LicenseType.AMATEUR, 7, "W1BOX", null));
    jdbcTemplate.update("UPDATE amateur_license SET po_box = '123' WHERE fcc_id = 7");

    assertRefused(claim("W1BOX", "PO Box 124"), NOT_VERIFIED);
    claim("W1BOX", "P.O. Box 123").andExpect(status().isCreated());
  }

  @Test
  void AC3_everyReasonGivesTheSameAnswerAndCostsNoLookup() throws Exception {
    testLicenses.save(
        new License(
            LicenseType.AMATEUR,
            7,
            "W1BAD",
            null,
            null,
            null,
            ADDRESS,
            null,
            null,
            null,
            null,
            true));
    testStations.add("W1OLD");
    int lookupsBefore = GeocodingStandIn.requestedPaths().size();
    int stationsBefore = countStations();

    List<String> answers =
        List.of(
            answerTo("W1TST", WRONG_ADDRESS),
            answerTo("W1XYZ", ADDRESS),
            answerTo("W1OLD", ADDRESS),
            answerTo("W1BAD", ADDRESS),
            answerTo("EMCOMM", ADDRESS));

    assertThat(answers).containsOnly(answers.getFirst());
    assertThat(JsonPath.<String>read(answers.getFirst(), "$.code")).isEqualTo(NOT_VERIFIED);
    assertThat(JsonPath.<String>read(answers.getFirst(), "$.detail"))
        .isEqualTo("We were unable to verify this callsign. Please try again.");
    assertThat(GeocodingStandIn.requestedPaths()).hasSize(lookupsBefore);
    assertThat(countStations()).isEqualTo(stationsBefore);
  }

  @Test
  void AC4_afterFiveFailedAttemptsNothingCanBeClaimedForOneHour() throws Exception {
    failToClaim(5);

    assertRefused(claim("W1TST", ADDRESS), "CLAIM_PAUSED");
    endPauseIn("1 minute");
    assertRefused(claim("W1TST", ADDRESS), "CLAIM_PAUSED");
    assertThat(secondsUntilThePauseEnds()).isLessThanOrEqualTo(60);
    endPauseIn("0 minutes");
    claim("W1TST", ADDRESS).andExpect(status().isCreated());
  }

  @Test
  void AC4_thePauseLastsOneHourAndOnlyForThisUser() throws Exception {
    failToClaim(5);

    assertThat(secondsUntilThePauseEnds()).isBetween(3500, 3600);
    claim(testLogin.signIn(addUser()), "W1TST", ADDRESS).andExpect(status().isCreated());
  }

  /** Otherwise someone could guess without end, with one address they know in between. */
  @Test
  void AC4_aRightAddressDoesNotCountButDoesNotClearFailedAttempts() throws Exception {
    failToClaim(4);
    claimed("W1TST");
    claimed("W1TST");

    assertRefused(claim("WRAA001", WRONG_ADDRESS), NOT_VERIFIED);
    assertRefused(claim("WRAA001", ADDRESS), "CLAIM_PAUSED");
  }

  @Test
  void AC4_attemptsAtTheSameMomentAreAllCounted() {
    List<CompletableFuture<String>> attempts =
        IntStream.range(0, 12)
            .mapToObj(attempt ->
                CompletableFuture.supplyAsync(() -> codeOf(login, "W1TST", WRONG_ADDRESS)))
            .toList();

    assertThat(attempts.stream().map(CompletableFuture::join))
        .filteredOn(NOT_VERIFIED::equals)
        .hasSize(5);
  }

  @Test
  void AC5_onlySomeoneWithTheRightAddressLearnsThatAStationIsClaimed() throws Exception {
    claimed("W1TST");
    Cookie other = testLogin.signIn(addUser());

    assertRefused(claim(other, "W1TST", WRONG_ADDRESS), NOT_VERIFIED);
    claim(other, "W1TST", ADDRESS)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("STATION_CLAIMED"));
    getStations().andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void AC5_aSecondStationOfTheSameKindIsRefusedUntilTheFirstIsReleased() throws Exception {
    testLicenses.save(amateur(7, "W1TWO"));
    claimed("W1TST");

    assertRefused(claim("W1TWO", ADDRESS), "STATION_KIND_TAKEN");
    release(HAM).andExpect(status().isNoContent());
    claim("W1TWO", ADDRESS).andExpect(status().isCreated());
  }

  @Test
  void AC5_twoUsersAtTheSameMomentCannotBothGetTheStation() throws Exception {
    Cookie other = testLogin.signIn(addUser());

    List<CompletableFuture<String>> claims =
        List.of(login, other).stream()
            .map(cookie -> CompletableFuture.supplyAsync(() -> codeOf(cookie, "W1TST", ADDRESS)))
            .toList();

    assertThat(claims.stream().map(CompletableFuture::join))
        .containsExactlyInAnyOrder("", "STATION_CLAIMED");
  }

  @Test
  void AC6_aClaimEndsEverySignInAndTheCallsignNeedsALogin() throws Exception {
    Cookie phone = testStations.signIn("W1TST");
    Cookie laptop = testStations.signIn("W1TST");
    testStations.signIn("W1ELSE");
    long stationId = testStations.stationId("W1TST");
    testLicenses.deleteAmateur();
    testLicenses.save(amateur(stationId, "W1TST"));

    claimed("W1TST");

    assertCallsign(null, phone);
    assertCallsign(null, laptop);
    assertThat(testStations.callsignsWithTokens()).containsExactly("W1ELSE");
    mockMvc
        .perform(json(post("/api/v1/station/sign-in"), "{\"callsign\": \"W1TST\"}"))
        .andExpect(jsonPath("$.code").value("STATION_CLAIMED"));
  }

  /** The sign-in has locked the Station, but isn't finished when the claim arrives. */
  @Test
  void AC6_aSignInAtTheSameMomentDoesNotSurviveTheClaim() throws Exception {
    claimed("W1TST");
    release(HAM);

    CompletableFuture<String> claim =
        transactionTemplate.execute(transaction -> {
          testStations.signIn("W1TST");
          CompletableFuture<String> request =
              CompletableFuture.supplyAsync(() -> codeOf(login, "W1TST", ADDRESS));
          testStations.awaitAWaitingLock();
          return request;
        });

    assertThat(claim.join()).isEmpty();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
  }

  @Test
  void AC7_aReleasedStationHasNoPersonalDetailsAndItsCallsignWorksWithoutAnAccount()
      throws Exception {
    claimed("W1TST");
    addDetails();

    release(HAM).andExpect(status().isNoContent());

    getStations().andExpect(jsonPath("$.length()").value(0));
    assertCallsign(null, login);
    assertDetailsErased();
    assertCallsign("W1TST", testStations.signIn("W1TST"));
  }

  @Test
  void AC7_deletingTheAccountReleasesBothStations() throws Exception {
    claimed("W1TST");
    claimed("WRAA001");
    addDetails();

    mockMvc
        .perform(delete("/api/v1/account").cookie(login).with(csrfToken()))
        .andExpect(status().isNoContent());

    assertDetailsErased();
    claim(testLogin.signIn(addUser()), "W1TST", ADDRESS).andExpect(status().isCreated());
    assertCallsign("WRAA001", testStations.signIn("WRAA001"));
  }

  @Test
  void AC7_aDeactivatedStationCanBeReleasedToo() throws Exception {
    claimed("W1TST");
    addDetails();
    setDeactivated(true);

    release(HAM).andExpect(status().isNoContent());

    assertDetailsErased();
  }

  @Test
  void AC7_nobodyReleasesTheStationOfSomeoneElse() throws Exception {
    claimed("W1TST");
    addDetails();
    Cookie other = testLogin.signIn(addUser());

    mockMvc
        .perform(delete(STATIONS + "/" + HAM).cookie(other).with(csrfToken()))
        .andExpect(status().isNotFound());
    getStations().andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void AC8_aDeactivatedStationStaysLinkedWithoutRightsAndWorksAgainLater() throws Exception {
    claimed("W1TST");
    setDeactivated(true);

    getStations().andExpect(jsonPath("$[0].isDeactivated").value(true));
    assertCallsign(null, login);

    setDeactivated(false);
    getStations().andExpect(jsonPath("$[0].isDeactivated").value(false));
    assertCallsign("W1TST", login);
  }

  @Test
  void AC10_aUserActsAsTheHamStationUntilTheySwitchAlsoInOtherBrowsers() throws Exception {
    claimed("WRAA001");
    claimed("W1TST");
    assertCallsign("W1TST", login);

    choose(GMRS).andExpect(status().isNoContent());
    assertCallsign("WRAA001", login);
    assertCallsign("WRAA001", testLogin.signIn(user));

    choose(HAM).andExpect(status().isNoContent());
    assertCallsign("W1TST", login);
  }

  @Test
  void AC10_theChoiceEndsWhenTheChosenStationIsReleased() throws Exception {
    claimed("WRAA001");
    claimed("W1TST");
    choose(GMRS);

    release(GMRS);
    assertCallsign("W1TST", login);
    claimed("WRAA001");
    assertCallsign("W1TST", login);
  }

  @Test
  void AC10_onlyAnOwnStationThatWorksCanBeChosen() throws Exception {
    claimed("W1TST");
    testStations.claim(addUser(), testStations.add("W1ELSE"));

    choose(testStations.stationId("W1ELSE")).andExpect(status().isNotFound());
    setDeactivated(true);
    choose(HAM).andExpect(status().isNotFound());
  }

  /** The Station is created outside a transaction, which takes time. */
  @Test
  void AC7_anAccountDeletedDuringTheClaimGetsNoStation() throws Exception {
    claimed("W1TST");
    release(HAM);

    CompletableFuture<String> claim =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.queryForList("SELECT id FROM station WHERE id = ? FOR UPDATE", HAM);
          CompletableFuture<String> request =
              CompletableFuture.supplyAsync(() -> codeOf(login, "W1TST", ADDRESS));
          testStations.awaitAWaitingLock();
          userAccountService.deleteUser(user);
          return request;
        });

    assertThat(claim.join()).isEqualTo("NOT_FOUND");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM user_account WHERE ham_station_id = ?", Integer.class, HAM))
        .isZero();
  }

  @Test
  void onlyALoggedInUserReachesStations() throws Exception {
    Cookie admin = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, UUID.randomUUID()));
    List<MockHttpServletRequestBuilder> requests =
        List.of(
            get(STATIONS),
            claimRequest("W1TST", ADDRESS),
            delete(STATIONS + "/5").with(csrfToken()),
            json(put("/api/v1/account/current-station"), "{\"stationId\": 5}"));

    for (MockHttpServletRequestBuilder request : requests) {
      mockMvc.perform(request).andExpect(status().isUnauthorized());
      mockMvc
          .perform(request.cookie(testStations.signIn("W1ELSE")))
          .andExpect(status().isUnauthorized());
      mockMvc.perform(request.cookie(admin)).andExpect(status().isForbidden());
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {ADDRESS, WRONG_ADDRESS})
  void neitherTheCallsignNorTheAddressIsLogged(String address, CapturedOutput log)
      throws Exception {
    claim("W1TST", address);
    claim("W1XYZ", address);

    assertThat(log.getAll()).doesNotContainIgnoringCase("W1TST", "W1XYZ", "Green St", "Wrong St");
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private void failToClaim(int times) throws Exception {
    for (int attempt = 0; attempt < times; attempt++) {
      assertRefused(claim("W1TST", WRONG_ADDRESS), NOT_VERIFIED);
    }
  }

  private void claimed(String callsign) throws Exception {
    claim(callsign, ADDRESS).andExpect(status().isCreated());
  }

  private ResultActions claim(String callsign, String address) throws Exception {
    return claim(login, callsign, address);
  }

  private ResultActions claim(Cookie cookie, String callsign, String address) throws Exception {
    return mockMvc.perform(claimRequest(callsign, address).cookie(cookie));
  }

  private String answerTo(String callsign, String address) throws Exception {
    return claim(callsign, address)
        .andExpect(status().isUnprocessableContent())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  /** Empty for a claim that succeeds. */
  private String codeOf(Cookie cookie, String callsign, String address) {
    try {
      MockHttpServletResponse response = claim(cookie, callsign, address).andReturn().getResponse();
      return response.getStatus() == 201
          ? ""
          : JsonPath.read(response.getContentAsString(), "$.code");
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static MockHttpServletRequestBuilder claimRequest(String callsign, String address) {
    return json(
        post(STATIONS), "{\"callsign\": \"" + callsign + "\", \"address\": \"" + address + "\"}");
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String body) {
    return request.contentType(MediaType.APPLICATION_JSON).content(body).with(csrfToken());
  }

  private static void assertRefused(ResultActions answer, String code) throws Exception {
    answer.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value(code));
  }

  private ResultActions getStations() throws Exception {
    return mockMvc.perform(get(STATIONS).cookie(login)).andExpect(status().isOk());
  }

  private ResultActions release(long id) throws Exception {
    return mockMvc.perform(delete(STATIONS + "/" + id).cookie(login).with(csrfToken()));
  }

  private ResultActions choose(long id) throws Exception {
    return mockMvc.perform(
        json(put("/api/v1/account/current-station"), "{\"stationId\": " + id + "}").cookie(login));
  }

  private void assertCallsign(String callsign, Cookie cookie) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.stationCallsign").value(callsign));
  }

  private void addDetails() {
    jdbcTemplate.update(
        "UPDATE station SET email = 'a@example.com', phone_number = '+1 402-555-0100',"
            + " credentials = 'EMT', district = 'D5', changed_first_name = 'Bob',"
            + " changed_last_name = 'Tester'");
  }

  private void assertDetailsErased() {
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM station WHERE num_nonnulls(email, phone_number, credentials,"
                    + " district, changed_first_name, changed_last_name) > 0",
                Integer.class))
        .isZero();
  }

  private void setDeactivated(boolean isDeactivated) {
    jdbcTemplate.update("UPDATE station SET is_deactivated = ? WHERE id = ?", isDeactivated, HAM);
  }

  private int countStations() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM station", Integer.class);
  }

  private void endPauseIn(String time) {
    jdbcTemplate.update(
        "UPDATE login_attempt SET expires_at = now() - interval '1 second' + CAST(? AS interval)",
        time);
  }

  private int secondsUntilThePauseEnds() {
    return jdbcTemplate.queryForObject(
        "SELECT extract(epoch FROM expires_at - now())::int FROM login_attempt", Integer.class);
  }
}
