package com.ncm.app.dao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.ncm.IntegrationTest;
import com.ncm.TestUsers;
import com.ncm.app.dao.group.GroupTypeRepository;
import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dao.net.NetTypeRepository;
import com.ncm.app.model.DefaultOrCustomEntry;
import com.ncm.app.model.group.GroupType;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.net.NetType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Group Types, Net Types and Bands, and what the database itself refuses (spec A3.1). */
class DefaultOrCustomEntryRepositoryIntegrationTest extends IntegrationTest {

  private static final List<String> TABLES = List.of("group_type", "net_type", "band");

  private final GroupTypeRepository groupTypeRepository;
  private final NetTypeRepository netTypeRepository;
  private final BandRepository bandRepository;
  private final TestUsers testUsers;
  private final JdbcTemplate jdbcTemplate;
  private UUID userId;

  @Autowired
  DefaultOrCustomEntryRepositoryIntegrationTest(
      GroupTypeRepository groupTypeRepository,
      NetTypeRepository netTypeRepository,
      BandRepository bandRepository,
      TestUsers testUsers,
      JdbcTemplate jdbcTemplate) {
    this.groupTypeRepository = groupTypeRepository;
    this.netTypeRepository = netTypeRepository;
    this.bandRepository = bandRepository;
    this.testUsers = testUsers;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addUser() {
    userId = addUserId();
  }

  @AfterEach
  void deleteCustomEntries() {
    TABLES.forEach(
        table -> jdbcTemplate.update("DELETE FROM " + table + " WHERE owner_id IS NOT NULL"));
  }

  @Test
  void AC1_theDefaultGroupTypesAreInTheOrderOfTheSpec() {
    assertThat(namesForUser(groupTypeRepository))
        .containsExactly(
            "ARES/RACES", "Club", "Social", "Event", "Scouts", "MARS", "Facility", "Other");
  }

  @Test
  void AC1_theDefaultNetTypesAreInTheOrderOfTheSpec() {
    assertThat(namesForUser(netTypeRepository))
        .containsExactly(
            "Check In", "Emergency", "Event", "Meeting", "Training", "Weather", "Weekly");
  }

  @Test
  void AC1_theDefaultBandsAreInTheOrderOfTheSpec() {
    assertThat(namesForUser(bandRepository))
        .containsExactly(
            "FRS", "GMRS", "Rptr 1", "Rptr 2", "PS", "160m", "80m", "60m", "40m", "30m", "20m",
            "17m", "15m", "12m", "10m", "6m", "2m", "1.25m", "70cm", "33cm", "23cm", "OOB");
  }

  @Test
  void AC2_aUserSeesTheirOwnEntriesFirstAndNotThoseOfOthers() {
    bandRepository.save(new Band("Zulu", userId));
    bandRepository.save(new Band("alpha", userId));
    bandRepository.save(new Band("Mine", addUserId()));

    assertThat(namesForUser(bandRepository))
        .startsWith("alpha", "Zulu", "FRS", "GMRS")
        .doesNotContain("Mine");
  }

  @Test
  void AC2_aCustomEntryHasItsOwnerAndIsNoDefault() {
    GroupType type = groupTypeRepository.save(new GroupType("Museum", userId));
    NetType netType = netTypeRepository.save(new NetType("Museum", userId));

    assertThat(List.of(type, netType))
        .extracting(DefaultOrCustomEntry::getOwnerId, DefaultOrCustomEntry::isDefault)
        .containsOnly(tuple(userId, false));
  }

  @ParameterizedTest
  @ValueSource(strings = {"group_type", "net_type", "band"})
  void AC2_aDefaultEntryWithAnOwnerOrACustomOneWithoutIsRefused(String table) {
    String check = table + "_default_check";

    assertRefused(() -> insert(table, "Test", true, userId, 1000), check);
    assertRefused(() -> insert(table, "Test", false, null, null), check);
    assertRefused(() -> insert(table, "Test", true, null, null), check);
    assertRefused(() -> insert(table, "Test", false, userId, 1000), check);
    assertRefused(
        () -> insert(table, "Test", false, UUID.randomUUID(), null), table + "_owner_id_fkey");
  }

  @ParameterizedTest
  @ValueSource(strings = {"group_type", "net_type", "band"})
  void AC2_oneOwnerCannotHaveTheSameNameTwiceIgnoringCapitals(String table) {
    insert(table, "Museum", false, userId, null);
    String index = table + "_active_name_idx";

    assertRefused(() -> insert(table, "mUSEUM", false, userId, null), index);
    assertThatCode(() -> insert(table, "Museum", false, addUserId(), null))
        .doesNotThrowAnyException();
    String defaultName =
        jdbcTemplate.queryForObject(
            "SELECT lower(name) FROM " + table + " WHERE position = 3", String.class);
    assertRefused(() -> insert(table, defaultName, true, null, 1000), index);
  }

  @ParameterizedTest
  @ValueSource(strings = {"group_type", "net_type", "band"})
  void AC4_aDeletedEntryStaysButIsNotFoundAndItsNameIsFreeAgain(String table) {
    insert(table, "Museum", false, userId, null);
    jdbcTemplate.update("UPDATE " + table + " SET is_deleted = true WHERE owner_id = ?", userId);

    assertThat(namesForUser(repositoryOf(table))).doesNotContain("Museum");
    insert(table, "Museum", false, userId, null);

    assertThat(namesForUser(repositoryOf(table))).containsOnlyOnce("Museum");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM " + table + " WHERE owner_id = ?", Integer.class, userId))
        .isEqualTo(2);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"", " ", " Museum", "123456789012345678901234567890123456789012345678901"})
  void aNameIsNeverEmptyOrSurroundedBySpacesOrLongerThan50(String name) {
    TABLES.forEach(table ->
        assertRefused(() -> insert(table, name, false, userId, null), table + "_name_check"));
  }

  private DefaultOrCustomEntryRepository<?> repositoryOf(String table) {
    return switch (table) {
      case "group_type" -> groupTypeRepository;
      case "net_type" -> netTypeRepository;
      default -> bandRepository;
    };
  }

  private List<String> namesForUser(DefaultOrCustomEntryRepository<?> repository) {
    return repository.findActiveForUser(userId).stream()
        .map(DefaultOrCustomEntry::getName)
        .toList();
  }

  private UUID addUserId() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests").id();
  }

  private void insert(
      String table, String name, boolean isDefault, UUID ownerId, Integer position) {
    jdbcTemplate.update(
        "INSERT INTO "
            + table
            + " (id, name, is_default, owner_id, position)"
            + " VALUES (?, ?, ?, ?, ?)",
        UUID.randomUUID(),
        name,
        isDefault,
        ownerId,
        position);
  }

  private static void assertRefused(Runnable insert, String constraint) {
    assertThatThrownBy(insert::run)
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining(constraint);
  }
}
