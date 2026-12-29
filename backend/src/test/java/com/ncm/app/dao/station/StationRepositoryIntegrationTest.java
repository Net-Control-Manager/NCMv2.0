package com.ncm.app.dao.station;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** What the database itself refuses (spec A2.4 AC5, AC6). */
class StationRepositoryIntegrationTest extends IntegrationTest {

  private final StationRepository stationRepository;
  private final UserAccountRepository userAccountRepository;
  private final TestUsers testUsers;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  StationRepositoryIntegrationTest(
      StationRepository stationRepository,
      UserAccountRepository userAccountRepository,
      TestUsers testUsers,
      JdbcTemplate jdbcTemplate) {
    this.stationRepository = stationRepository;
    this.userAccountRepository = userAccountRepository;
    this.testUsers = testUsers;
    this.jdbcTemplate = jdbcTemplate;
  }

  @AfterEach
  void deleteStations() {
    jdbcTemplate.update("UPDATE user_account SET ham_station_id = null, gmrs_station_id = null");
    jdbcTemplate.update("DELETE FROM station");
  }

  @Test
  void AC5_aStationHasTheFccIdAndTheDetailsOfItsLicense() {
    save(1, "W1TST");

    Station station = stationRepository.findById(1L).orElseThrow();
    assertThat(station.getCallsign()).isEqualTo("W1TST");
    assertThat(station.getLicenseType()).isEqualTo(LicenseType.AMATEUR);
    assertThat(station.getFirstName()).isEqualTo("Robin");
    assertThat(station.getCountry()).isEqualTo("US");
    assertThat(station.getDateCreated()).isNotNull();
    assertThat(station.isDeactivated()).isFalse();
    assertThat(station.getLatLong()).isNull();
  }

  @Test
  void AC5_theDatabaseRefusesASecondStationWithTheSameId() {
    save(1, "W1TST");

    assertThatThrownBy(() -> save(1, "W1TSU"))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("station_pkey");
  }

  @Test
  void AC5_theDatabaseRefusesASecondActiveStationWithTheSameCallsign() {
    save(1, "W1TST");

    assertThatThrownBy(() -> save(2, "W1TST"))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("station_active_callsign_idx");
  }

  @Test
  void AC5_deactivatedStationsMayShareACallsign() {
    save(1, "W1TST");
    deactivate(1);
    save(2, "W1TST");
    deactivate(2);

    save(3, "W1TST");

    assertThat(stationRepository.count()).isEqualTo(3);
  }

  @Test
  void AC6_aUserCanBeLinkedToOneHamAndOneGmrsStation() {
    save(1, "W1TST");
    saveGmrs(2, "WRAA001");
    AccountName user = addUser();

    linkHam(user, 1);
    linkGmrs(user, 2);

    assertThat(userAccountRepository.findById(user.id()).orElseThrow())
        .extracting("hamStationId", "gmrsStationId")
        .containsExactly(1L, 2L);
  }

  @Test
  void AC6_theDatabaseRefusesAStationThatIsLinkedToAnotherUser() {
    save(1, "W1TST");
    saveGmrs(2, "WRAA001");
    AccountName first = addUser();
    linkHam(first, 1);
    linkGmrs(first, 2);
    AccountName second = addUser();

    assertThatThrownBy(() -> linkHam(second, 1))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(() -> linkGmrs(second, 2))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void AC6_theDatabaseRefusesAStationOfTheOtherTypeAndOneThatDoesNotExist() {
    save(1, "W1TST");
    saveGmrs(2, "WRAA001");
    AccountName user = addUser();

    assertThatThrownBy(() -> linkHam(user, 2)).isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(() -> linkGmrs(user, 1)).isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(() -> linkHam(user, 3)).isInstanceOf(DataIntegrityViolationException.class);
  }

  private void save(long id, String callsign) {
    save(LicenseType.AMATEUR, id, callsign);
  }

  private void saveGmrs(long id, String callsign) {
    save(LicenseType.GMRS, id, callsign);
  }

  private void save(LicenseType type, long id, String callsign) {
    stationRepository.save(
        new Station(
            new License(
                type, id, callsign, null, "Robin", "Example", null, null, null, null, false)));
  }

  private void deactivate(long id) {
    jdbcTemplate.update("UPDATE station SET is_deactivated = true WHERE id = ?", id);
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private void linkHam(AccountName user, long stationId) {
    jdbcTemplate.update(
        "UPDATE user_account SET ham_station_id = ? WHERE id = ?", stationId, user.id());
  }

  private void linkGmrs(AccountName user, long stationId) {
    jdbcTemplate.update(
        "UPDATE user_account SET gmrs_station_id = ? WHERE id = ?", stationId, user.id());
  }
}
