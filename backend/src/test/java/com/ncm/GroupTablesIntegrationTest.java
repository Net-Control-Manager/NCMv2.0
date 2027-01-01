package com.ncm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.app.util.validators.GeoJsonValidator;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** The tables of spec A3.1 §3.1 with their links, and the ones that no class uses yet. */
class GroupTablesIntegrationTest extends IntegrationTest {

  private static final String POINT =
      """
      {"type": "Feature", "properties": {"name": "Repeater"},
       "geometry": {"type": "Point", "coordinates": [-94.38, 38.91]}}
      """;

  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  GroupTablesIntegrationTest(
      TestGroups testGroups, TestUsers testUsers, JdbcTemplate jdbcTemplate) {
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.jdbcTemplate = jdbcTemplate;
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  /** The columns with a semicolon between them link to the same table together. */
  @ParameterizedTest
  @CsvSource({
    "group_type, owner_id, user_account",
    "net_type, owner_id, user_account",
    "band, owner_id, user_account",
    "ncm_group, group_type_id, group_type",
    "group_logo, group_id, ncm_group",
    "group_manager, group_id, ncm_group",
    "group_manager, user_id, user_account",
    "group_manager, added_by_user_id, user_account",
    "group_manager_invitation, group_id, ncm_group",
    "group_manager_invitation, invited_by_user_id, user_account",
    "group_frequency, group_id, ncm_group",
    "group_frequency, band_id, band",
    "group_preamble, group_id, ncm_group",
    "group_preamble, added_by_user_id, user_account",
    "group_closing, group_id, ncm_group",
    "group_closing, added_by_user_id, user_account",
    "roll_call, group_id, ncm_group",
    "roll_call_callsign, roll_call_id, roll_call",
    "net_template, group_id, ncm_group",
    "net_template, net_type_id, net_type",
    "net_template, group_id;roll_call_id, roll_call",
    "net_template_band, net_template_id, net_template",
    "net_template_band, band_id, band",
    "net_template_frequency, net_template_id, net_template",
    "net_template_frequency, band_id, band",
    "group_poi_type, group_id, ncm_group",
    "group_poi_type, added_by_user_id, user_account",
    "group_poi, group_id, ncm_group",
    "group_poi, group_id;group_poi_type_id, group_poi_type",
    "group_poi, added_by_user_id, user_account"
  })
  void AC1_everyTableHasItsLinks(String table, String columns, String linkedTable) {
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT pg_get_constraintdef(oid) FROM pg_constraint"
                    + " WHERE contype = 'f' AND conrelid = ?::regclass",
                String.class,
                table))
        .anyMatch(link ->
            link.startsWith(
                "FOREIGN KEY (%s) REFERENCES %s("
                    .formatted(columns.replace(";", ", "), linkedTable)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"image", "icon"})
  void aPictureIsNeitherEmptyNorLargerThan64KiB(String column) {
    UUID groupId = testGroups.add("Test Club");

    assertThatCode(() -> savePicture(column, groupId, new byte[65_536])).doesNotThrowAnyException();
    testGroups.deleteAll();
    UUID other = testGroups.add("Test Club");
    for (int size : new int[] {0, 65_537}) {
      assertThatThrownBy(() -> savePicture(column, other, new byte[size]))
          .isInstanceOf(DataIntegrityViolationException.class)
          .hasMessageContaining(column + "_check");
    }
  }

  @Test
  void AC6_theDatabaseRefusesAPoiThatIsNoJsonObjectOrTooLong() {
    UUID groupId = testGroups.add("Test Club");
    UUID typeId = addPoiType(groupId, new byte[1]);

    assertThatCode(() -> addPoi(groupId, typeId, POINT)).doesNotThrowAnyException();
    assertThatThrownBy(() -> addPoi(groupId, typeId, "{\"type\": "))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("invalid input syntax for type json");
    assertThatThrownBy(() -> addPoi(groupId, typeId, "[]"))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("group_poi_geo_json_check");
    assertThatThrownBy(() -> addPoi(groupId, typeId, "{\"name\": \"" + "x".repeat(100_000) + "\"}"))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("group_poi_geo_json_check");
  }

  /** As many of them as the validator accepts, because the database counts the written-out text. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "0",
        "-1e98",
        "1e-98",
        "-0.00",
        "1E+2",
        "true",
        "{}",
        "[[]]",
        "{\"\": 0}",
        "\"\"",
        "\"\\u0001\\b\\/\\\\u0000\\\"\"",
        "\"\\ud83d\\ude00\"",
        "\"\ud83d\ude00\u007f\uffff\""
      })
  void AC6_theDatabaseStoresWhatTheValidatorAccepts(String value) {
    UUID groupId = testGroups.add("Test Club");
    UUID typeId = addPoiType(groupId, new byte[1]);
    int most = 1;
    while (most < 100_000 && GeoJsonValidator.isValid(pointWith(value, most + 100))) {
      most += 100;
    }
    String longest = pointWith(value, most);

    assertThat(most).isGreaterThan(100);
    assertThatCode(() -> addPoi(groupId, typeId, longest)).doesNotThrowAnyException();
  }

  /** Why the validator refuses them. */
  @ParameterizedTest
  @ValueSource(strings = {"1e200000", "\"\\u0000\"", "\"\\ud800\""})
  void AC6_theDatabaseCannotStoreWhatTheValidatorRefuses(String value) {
    UUID groupId = testGroups.add("Test Club");
    UUID typeId = addPoiType(groupId, new byte[1]);

    assertThat(GeoJsonValidator.isValid(pointWith(value, 1))).isFalse();
    assertThatThrownBy(() -> addPoi(groupId, typeId, pointWith(value, 1)))
        .isInstanceOf(DataAccessException.class);
  }

  @Test
  void AC1_aPoiHasATypeOfItsOwnGroup() {
    UUID groupId = testGroups.add("Test Club");
    UUID foreignType = addPoiType(testGroups.add("Other Club"), new byte[1]);

    assertThatThrownBy(() -> addPoi(groupId, foreignType, POINT))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("group_poi_type_fkey");
  }

  private static String pointWith(String value, int times) {
    String list = "[" + (value + ",").repeat(times - 1) + value + "]";
    return POINT.replace("{\"name\"", "{\"note\": " + list + ", \"name\"");
  }

  private void savePicture(String column, UUID groupId, byte[] picture) {
    if (column.equals("icon")) {
      addPoiType(groupId, picture);
    } else {
      jdbcTemplate.update(
          "INSERT INTO group_logo (group_id, image) VALUES (?, ?)", groupId, picture);
    }
  }

  private UUID addPoiType(UUID groupId, byte[] icon) {
    return jdbcTemplate.queryForObject(
        "INSERT INTO group_poi_type (id, group_id, name, icon, added_by_user_id, date_added)"
            + " VALUES (gen_random_uuid(), ?, 'Repeater', ?, ?, now()) RETURNING id",
        UUID.class,
        groupId,
        icon,
        addUserId());
  }

  private void addPoi(UUID groupId, UUID typeId, String geoJson) {
    jdbcTemplate.update(
        "INSERT INTO group_poi"
            + " (id, group_id, group_poi_type_id, geo_json, added_by_user_id, date_added)"
            + " VALUES (gen_random_uuid(), ?, ?, ?::jsonb, ?, now())",
        groupId,
        typeId,
        geoJson,
        addUserId());
  }

  private UUID addUserId() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests").id();
  }
}
