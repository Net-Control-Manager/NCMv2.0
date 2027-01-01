package com.ncm.app.dao.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestGroups;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupFrequency;
import com.ncm.app.model.net.BandFrequency;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Groups, their managers and frequencies, and what the database itself refuses (spec A3.1). */
class GroupRepositoryIntegrationTest extends IntegrationTest {

  private final GroupRepository groupRepository;
  private final GroupManagerRepository groupManagerRepository;
  private final GroupFrequencyRepository groupFrequencyRepository;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final JdbcTemplate jdbcTemplate;
  private UUID groupId;

  @Autowired
  GroupRepositoryIntegrationTest(
      GroupRepository groupRepository,
      GroupManagerRepository groupManagerRepository,
      GroupFrequencyRepository groupFrequencyRepository,
      TestGroups testGroups,
      TestUsers testUsers,
      JdbcTemplate jdbcTemplate) {
    this.groupRepository = groupRepository;
    this.groupManagerRepository = groupManagerRepository;
    this.groupFrequencyRepository = groupFrequencyRepository;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addGroup() {
    groupId = testGroups.add("Test Club");
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  @Test
  void AC3_frequenciesKeepTheirOrderAlsoAfterTwoChangePlaces() {
    addFrequency("146.520 MHz", 0);
    addFrequency("7.200 MHz", 1);
    addFrequency("3.900 MHz", 2);
    assertFrequencies("146.520 MHz", "7.200 MHz", "3.900 MHz");

    jdbcTemplate.update(
        "UPDATE group_frequency SET position = 2 - position WHERE group_id = ?", groupId);

    assertFrequencies("3.900 MHz", "7.200 MHz", "146.520 MHz");
  }

  @Test
  void AC3_twoFrequenciesCannotHaveTheSamePlace() {
    addFrequency("146.520 MHz", 0);

    assertThatThrownBy(() -> addFrequency("7.200 MHz", 0))
        .hasStackTraceContaining("group_frequency_group_id_position_key");
  }

  @Test
  void AC4_aDeletedGroupStaysButIsNotFound() {
    assertThat(groupRepository.findActiveById(groupId)).map(Group::getName).contains("Test Club");

    testGroups.markDeleted(groupId);

    assertThat(groupRepository.findActiveById(groupId)).isEmpty();
    assertThat(groupRepository.findById(groupId)).map(Group::isDeleted).contains(true);
  }

  @ParameterizedTest
  @ValueSource(strings = {"is_deleted", "is_suspended"})
  void AC5_aManagerWhoseAccountIsBlockedIsNotActive(String column) {
    AccountName manager = addUser();
    testGroups.addManager(groupId, manager);
    assertThat(groupManagerRepository.isActiveManager(groupId, manager.id())).isTrue();

    jdbcTemplate.update("UPDATE user_account SET " + column + " = true WHERE id = ?", manager.id());

    assertThat(groupManagerRepository.isActiveManager(groupId, manager.id())).isFalse();
    assertThat(groupManagerRepository.count()).isOne();
  }

  @Test
  void aUserManagesAGroupOnlyOnce() {
    AccountName manager = addUser();
    testGroups.addManager(groupId, manager);

    assertThatThrownBy(() -> testGroups.addManager(groupId, manager))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("group_manager_group_id_user_id_key");
  }

  /** The website becomes a link, so it must never run a script. */
  @ParameterizedTest
  @CsvSource({
    "website, javascript:alert(1)",
    "website, example.com",
    "name, ''",
    "callsign, ' W1TST'",
    "callsign, 123456789012345678901"
  })
  void theDatabaseRefusesUnsafeOrUselessValues(String column, String value) {
    assertThatThrownBy(() -> changeGroup(column, value))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ncm_group_" + column + "_check");
  }

  @Test
  void aCallsignMayHaveAnyForm() {
    changeGroup("callsign", "Küste/7 (club)");
    changeGroup("website", "https://example.com/club");

    assertThat(groupRepository.findActiveById(groupId))
        .map(Group::getCallsign)
        .contains("Küste/7 (club)");
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private void addFrequency(String frequency, int position) {
    UUID bandId = testGroups.defaultId("band", "2m");
    groupFrequencyRepository.save(
        new GroupFrequency(groupId, new BandFrequency(bandId, frequency, null), position));
  }

  private void assertFrequencies(String... frequencies) {
    assertThat(groupFrequencyRepository.findByGroupIdOrderByPosition(groupId))
        .extracting(saved -> saved.getFrequency().frequency())
        .containsExactly(frequencies);
  }

  private void changeGroup(String column, String value) {
    jdbcTemplate.update("UPDATE ncm_group SET " + column + " = ? WHERE id = ?", value, groupId);
  }
}
