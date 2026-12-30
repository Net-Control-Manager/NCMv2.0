package com.ncm.app.service.station;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static com.ncm.TestLicenses.amateur;
import static com.ncm.TestLicenses.gmrs;
import static com.ncm.TestLicenses.license;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.GeocodingStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestGeocoding;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** What Admins do with Stations (spec A2.7 AC14 to AC17). */
class StationManagementIntegrationTest extends IntegrationTest {

  private static final String STATIONS = "/api/v1/admin/stations";
  private static final long OLD = 5;
  private static final long NEW = 7;
  private static final String TYPED = "38.5, -94.25";

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLicenses testLicenses;
  private final TestStations testStations;
  private final TestGeocoding testGeocoding;
  private final TestUsers testUsers;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final StationImportService stationImportService;
  private final StationSyncService stationSyncService;
  private final StationRecordService stationRecordService;
  private final StationRepository stationRepository;
  private final JdbcTemplate jdbcTemplate;
  private Cookie cookie;

  @Autowired
  StationManagementIntegrationTest(
      MockMvc mockMvc,
      TestLicenses testLicenses,
      TestStations testStations,
      TestGeocoding testGeocoding,
      TestUsers testUsers,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      StationImportService stationImportService,
      StationSyncService stationSyncService,
      StationRecordService stationRecordService,
      StationRepository stationRepository,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLicenses = testLicenses;
    this.testStations = testStations;
    this.testGeocoding = testGeocoding;
    this.testUsers = testUsers;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.stationImportService = stationImportService;
    this.stationSyncService = stationSyncService;
    this.stationRecordService = stationRecordService;
    this.stationRepository = stationRepository;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void prepare() throws Exception {
    testGeocoding.setKeys();
    testGeocoding.everythingIsFound();
    cookie = testLogin.signInWithCode(admin);
  }

  @AfterEach
  void deleteEverything() {
    testGeocoding.reset();
    testStations.deleteAll();
    testLicenses.deleteAll();
  }

  @Test
  void AC14_licensedAndTemporaryStationsAreInOneList() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    imported(gmrs(9, "WRAA001"));
    testStations.signInTemporarily("EMCOMM");
    testStations.claim(newUser(), NEW);

    search("{\"text\": \"\"}", "?sort=callsign")
        .andExpect(jsonPath("$.page.totalElements").value(3))
        .andExpect(jsonPath("$.content[0].callsign").value("EMCOMM"))
        .andExpect(jsonPath("$.content[0].kind").value("TEMPORARY"))
        .andExpect(jsonPath("$.content[0].isLocationMissing").value(true))
        .andExpect(jsonPath("$.content[1].id").value("7"))
        .andExpect(jsonPath("$.content[1].kind").value("HAM"))
        .andExpect(jsonPath("$.content[1].firstName").value("Robin"))
        .andExpect(jsonPath("$.content[1].isClaimed").value(true))
        .andExpect(jsonPath("$.content[1].isLocationMissing").value(false))
        .andExpect(jsonPath("$.content[2].kind").value("GMRS"))
        .andExpect(jsonPath("$.content[2].isClaimed").value(false));
  }

  @Test
  void AC14_theListIsSearchedSortedFilteredAndPaged() throws Exception {
    imported(amateur(OLD, "W1OLD"));
    imported(amateur(NEW, "W1NEW"));
    jdbcTemplate.update("UPDATE station SET changed_first_name = 'Zed' WHERE id = ?", OLD);
    jdbcTemplate.update(
        "UPDATE station SET lat_long = NULL, is_deactivated = true WHERE id = ?", NEW);

    assertFound("{\"text\": \"1ol\"}", "W1OLD");
    assertFound("{\"text\": \"zED exam\"}", "W1OLD");
    assertFound("{\"text\": \"robin\"}", "W1NEW", "W1OLD");
    assertFound("{\"text\": \"\", \"kind\": \"GMRS\"}");
    assertFound("{\"text\": \"\", \"status\": \"DEACTIVATED\"}", "W1NEW");
    assertFound("{\"text\": \"\", \"isLocationMissing\": false}", "W1OLD");
    search("{\"text\": \"\"}", "?sort=firstName,desc&size=1")
        .andExpect(jsonPath("$.content[0].callsign").value("W1OLD"))
        .andExpect(jsonPath("$.page.totalPages").value(2));
    request(post(STATIONS + "/search?sort=email"), "{\"text\": \"\"}")
        .andExpect(jsonPath("$.code").value("SORT_UNKNOWN"));
  }

  @Test
  void AC14_anExpiredTemporaryStationIsNotShownAsActive() throws Exception {
    testStations.signInTemporarily("EMCOMM");
    jdbcTemplate.update("UPDATE temporary_station SET created_at = now() - interval '7 days'");

    search("{\"text\": \"emcomm\"}", "")
        .andExpect(jsonPath("$.content[0].status").value("DEACTIVATED"));
  }

  @Test
  void AC14_namesAreChangedAndTheFccsComeBack() throws Exception {
    imported(amateur(NEW, "W1NEW"));

    changeNames("Bob", 0).andExpect(status().isNoContent());
    assertThat(station(NEW).getShownFirstName()).isEqualTo("Bob");
    assertThat(station(NEW).getFirstName()).isEqualTo("Robin");

    changeNames(" ", 1).andExpect(status().isNoContent());
    assertThat(station(NEW).getShownFirstName()).isEqualTo("Robin");
    assertThat(recordedActions()).containsOnly(by(admin, "STATION_NAMES_CHANGED")).hasSize(2);
  }

  @Test
  void AC14_aChangeMadeMeanwhileIsNeverOverwritten() throws Exception {
    imported(amateur(OLD, "W1OLD"));
    imported(amateur(NEW, "W1NEW"));
    changeNames("Bob", 0);

    assertCode(changeNames("Eve", 0), 409, "CONFLICT");
    assertCode(enterPrevious("W1OLD", 0), 409, "CONFLICT");
    assertCode(typeLocation(TYPED, 0), 409, "CONFLICT");
    assertCode(resetLocation(0), 409, "CONFLICT");

    assertThat(station(NEW).getShownFirstName()).isEqualTo("Bob");
    assertThat(recordedActions()).hasSize(1);
  }

  @Test
  void AC14_thePreviousCallsignLinksTheOldStation() throws Exception {
    imported(ofAnotherLicensee(OLD));
    imported(amateur(NEW, "W1NEW"));
    testStations.signIn("W1OLD");

    enterPrevious("w1old", 0).andExpect(status().isNoContent());

    Station old = station(OLD);
    assertThat(old.getReplacedByStationId()).isEqualTo(NEW);
    assertThat(old.isDeactivated()).isTrue();
    assertThat(testStations.callsignsWithTokens()).isEmpty();
    assertThat(recordedActions()).containsExactly(by(admin, "STATION_PREVIOUS_CALLSIGN_ENTERED"));
    assertFound("{\"text\": \"\", \"status\": \"REPLACED\"}", "W1OLD");
    testLicenses.delete(ofAnotherLicensee(OLD));
    assertThat(stationImportService.importStation("W1OLD").callsign()).isEqualTo("W1NEW");
  }

  @Test
  void AC14_theStationOfAnotherUserIsNeverLinked() throws Exception {
    imported(amateur(OLD, "W1OLD"));
    imported(amateur(NEW, "W1NEW"));
    testStations.claim(newUser(), OLD);

    assertCode(enterPrevious("W1OLD", 0), 409, "PREVIOUS_STATION_CLAIMED");

    assertThat(station(OLD).isReplaced()).isFalse();
    assertThat(station(OLD).isDeactivated()).isFalse();
    assertThat(recordedActions()).isEmpty();
  }

  @Test
  void AC14_onlyAnOlderHamStationCanBeLinked() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    imported(amateur(9, "W1XYZ"));

    assertCode(enterPrevious("W1XYZ", 0), 422, "PREVIOUS_STATION_UNKNOWN");
    assertCode(enterPrevious("W1NEW", 0), 422, "PREVIOUS_STATION_UNKNOWN");
    assertCode(enterPrevious("W1ABC", 0), 422, "PREVIOUS_STATION_UNKNOWN");
  }

  @Test
  void AC14_theSameLicenseesStationIsLinkedAndNeverAGuessedOne() throws Exception {
    imported(amateur(3, "W1OLD"));
    testLicenses.delete(amateur(3, "W1OLD"));
    imported(ofAnotherLicensee(OLD));
    imported(amateur(NEW, "W1NEW"));
    jdbcTemplate.update("UPDATE station SET frn = '1' WHERE id = 3");

    assertCode(enterPrevious("W1OLD", 0), 422, "PREVIOUS_STATION_UNCLEAR");

    jdbcTemplate.update("UPDATE station SET frn = '0001234567' WHERE id = 3");
    enterPrevious("W1OLD", 0).andExpect(status().isNoContent());
    assertThat(station(3).isReplaced()).isTrue();
    assertThat(station(OLD).isReplaced()).isFalse();
  }

  @Test
  void AC15_theLicenseAddressIsLookedUpAgain() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    typeLocation(TYPED, 0).andExpect(status().isNoContent());

    resetLocation(1).andExpect(status().isNoContent());

    assertThat(station(NEW).getLatLong().getY()).isEqualTo(38.9142);
    assertThat(station(NEW).isLocationTyped()).isFalse();
    assertThat(recordedActions())
        .containsExactly(by(admin, "STATION_LOCATION_TYPED"), by(admin, "STATION_LOCATION_RESET"));
  }

  @Test
  void AC15_ifTheLookupFailsTheOldLocationStays() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    typeLocation(TYPED, 0);

    GeocodingStandIn.reply(TestGeocoding.SEARCH, 200, "{\"results\": []}");
    assertCode(resetLocation(1), 422, "LOCATION_NOT_FOUND");
    GeocodingStandIn.reply(TestGeocoding.SEARCH, 500, "{}");
    assertCode(resetLocation(1), 502, "LOCATION_SERVICE_FAILED");
    testLicenses.save(license(LicenseType.AMATEUR, NEW, "W1NEW", null));
    assertCode(resetLocation(1), 422, "LICENSE_WITHOUT_STREET");
    testLicenses.delete(amateur(NEW, "W1NEW"));
    assertCode(resetLocation(1), 422, "NO_ACTIVE_LICENSE");

    assertTypedLocation();
  }

  @Test
  void AC16_everyFormOfALocationCanBeTyped() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    List<String> forms =
        List.of(
            TYPED,
            "EM28",
            "filled.count.soap",
            "220 SE Green St, Lee's Summit, MO",
            "{\\\"streets\\\": [\\\"Douglas\\\", \\\"Tudor\\\"], \\\"city\\\": \\\"Lee's Summit\\\"}");

    for (String form : forms) {
      typeLocation(form, station(NEW).getVersion()).andExpect(status().isNoContent());
      assertThat(station(NEW).hasLocation()).isTrue();
    }
  }

  @Test
  void AC16_aLocationThatIsNotFoundChangesNothing() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    typeLocation(TYPED, 0);
    GeocodingStandIn.reply(TestGeocoding.SEARCH, 200, "{\"results\": []}");

    assertCode(typeLocation("99999 Nowhere Rd", 1), 422, "LOCATION_NOT_FOUND");

    assertTypedLocation();
  }

  @Test
  void AC16_theWeeklyUpdateKeepsItUntilTheAddressChanges() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    typeLocation(TYPED, 0);
    jdbcTemplate.update("UPDATE station SET what3words = NULL");

    stationSyncService.syncStations();
    assertTypedLocation();

    testLicenses.save(license(LicenseType.AMATEUR, NEW, "W1NEW", "1 New Street"));
    stationSyncService.syncStations();
    assertThat(station(NEW).getLatLong().getY()).isEqualTo(38.9142);
    assertThat(station(NEW).isLocationTyped()).isFalse();
  }

  /** Otherwise the update would look the address up, and report it, every week. */
  @Test
  void AC16_itSolvesAnAddressThatCannotBeFound() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    License moved = license(LicenseType.AMATEUR, NEW, "W1NEW", "Nowhere 1");
    testLicenses.save(moved);
    typeLocation(TYPED, 0).andExpect(status().isNoContent());
    int before = GeocodingStandIn.requestedPaths().size();

    stationSyncService.syncStations();

    assertThat(GeocodingStandIn.requestedPaths()).hasSize(before);
    assertThat(station(NEW).getAddressHash()).isEqualTo(moved.addressHash());
    assertTypedLocation();
  }

  @Test
  void AC16_itSurvivesAnUpdateWhoseLookupStartedBefore() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    typeLocation(TYPED, 0);

    stationRecordService.updateDetailsAndLocation(amateur(NEW, "W1NEW"), LocationDto.UNKNOWN);

    assertTypedLocation();
  }

  @Test
  void AC16_aStationThatEndedHasNoLocationToChange() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    jdbcTemplate.update("UPDATE station SET is_deactivated = true");

    typeLocation(TYPED, 0).andExpect(status().isNotFound());
    resetLocation(0).andExpect(status().isNotFound());
  }

  @Test
  void AC17_anAdminSeesWhereAStationIs() throws Exception {
    imported(amateur(NEW, "W1NEW"));

    getLocation()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.latitude").value(38.9142))
        .andExpect(jsonPath("$.longitude").value(-94.3781))
        .andExpect(jsonPath("$.what3words").value("filled.count.soap"))
        .andExpect(jsonPath("$.gridSquare").isNotEmpty())
        .andExpect(jsonPath("$.county").value("Jackson"))
        .andExpect(jsonPath("$.city").value("Lee's Summit"))
        .andExpect(jsonPath("$.isLocationTyped").value(false))
        .andExpect(
            jsonPath("$.mapTileUrl").value("https://tile.openstreetmap.org/{z}/{x}/{y}.png"));
    typeLocation(TYPED, 0);
    getLocation().andExpect(jsonPath("$.isLocationTyped").value(true));
  }

  @Test
  void AC17_aStationWithoutALocationSaysSo() throws Exception {
    imported(license(LicenseType.AMATEUR, NEW, "W1NEW", null));

    getLocation().andExpect(status().isOk()).andExpect(jsonPath("$.latitude").doesNotExist());
  }

  @Test
  void AC17_onlyAnAdminSeesALocation() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    cookie = testLogin.signIn(newUser());

    getLocation().andExpect(status().isForbidden());
  }

  @Test
  void AC3_everyChangeNeedsAnAdminWithARecentCode() throws Exception {
    imported(amateur(NEW, "W1NEW"));
    cookie = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));
    search("{\"text\": \"\"}", "");
    assertAllRefused();

    cookie = testLogin.signIn(newUser());
    request(post(STATIONS + "/search"), "{\"text\": \"\"}").andExpect(status().isForbidden());
    assertAllRefused();
    assertThat(station(NEW).getVersion()).isZero();
  }

  /** The record can never be emptied, so it also has what other tests did to this Station. */
  private List<String> recordedActions() {
    return testAdminActions.on("7").stream()
        .filter(action -> action.endsWith(admin.id().toString()))
        .toList();
  }

  private void assertAllRefused() throws Exception {
    changeNames("Bob", 0).andExpect(status().isForbidden());
    enterPrevious("W1OLD", 0).andExpect(status().isForbidden());
    typeLocation(TYPED, 0).andExpect(status().isForbidden());
    resetLocation(0).andExpect(status().isForbidden());
  }

  private void assertTypedLocation() {
    assertThat(station(NEW).getLatLong().getY()).isEqualTo(38.5);
    assertThat(station(NEW).getLatLong().getX()).isEqualTo(-94.25);
    assertThat(station(NEW).isLocationTyped()).isTrue();
  }

  private void assertFound(String filter, String... callsigns) throws Exception {
    ResultActions answer =
        search(filter, "?sort=callsign")
            .andExpect(jsonPath("$.content.length()").value(callsigns.length));
    for (int index = 0; index < callsigns.length; index++) {
      answer.andExpect(jsonPath("$.content[" + index + "].callsign").value(callsigns[index]));
    }
  }

  private static void assertCode(ResultActions answer, int status, String code) throws Exception {
    answer.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
  }

  private void imported(License license) {
    testLicenses.save(license);
    stationImportService.importStation(license.callsign());
  }

  /** W1OLD, with another registration number than all others here. */
  private static License ofAnotherLicensee(long fccId) {
    return new License(
        LicenseType.AMATEUR,
        fccId,
        "W1OLD",
        "Example, Sam",
        "Sam",
        "Example",
        "1 Main St",
        "Lee's Summit",
        "MO",
        "64063",
        "0007654321",
        false);
  }

  private AccountName newUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private Station station(long id) {
    return stationRepository.findById(id).orElseThrow();
  }

  private ResultActions search(String filter, String query) throws Exception {
    return request(post(STATIONS + "/search" + query), filter).andExpect(status().isOk());
  }

  private ResultActions changeNames(String firstName, long version) throws Exception {
    return request(
        put(STATIONS + "/7/names"),
        "{\"changedFirstName\": \"" + firstName + "\", \"version\": " + version + "}");
  }

  private ResultActions enterPrevious(String callsign, long version) throws Exception {
    return request(
        put(STATIONS + "/7/previous-callsign"),
        "{\"callsign\": \"" + callsign + "\", \"version\": " + version + "}");
  }

  private ResultActions typeLocation(String location, long version) throws Exception {
    return request(
        put(STATIONS + "/7/location"),
        "{\"location\": \"" + location + "\", \"version\": " + version + "}");
  }

  private ResultActions getLocation() throws Exception {
    return mockMvc.perform(get(STATIONS + "/7/location").cookie(cookie));
  }

  private ResultActions resetLocation(long version) throws Exception {
    return request(post(STATIONS + "/7/location/reset"), "{\"version\": " + version + "}");
  }

  private ResultActions request(MockHttpServletRequestBuilder request, String json)
      throws Exception {
    return mockMvc.perform(
        request
            .contentType(MediaType.APPLICATION_JSON)
            .content(json)
            .cookie(cookie)
            .with(csrfToken()));
  }
}
