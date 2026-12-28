package com.ncm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class DatabaseSetupIntegrationTest extends IntegrationTest {

  private final JdbcTemplate jdbcTemplate;
  private final Flyway flyway = ncmFlyway();

  @Autowired
  DatabaseSetupIntegrationTest(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void AC12_flywayBaselineEnablesPostgis() {
    assertThat(flyway.info().applied())
        .extracting(MigrationInfo::getScript)
        .contains("V1__enable_postgis.sql");
    assertThat(queryForString("SELECT ST_AsText('POINT(-97 35)'::geography)"))
        .isEqualTo("POINT(-97 35)");
  }

  @Test
  void AC15_initScriptCreatesRolesAndSchema() {
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT rolname FROM pg_roles WHERE rolname LIKE 'ncm%' AND NOT rolsuper",
                String.class))
        .containsExactlyInAnyOrder(
            "ncm_migrator", "ncm_app", "ncm_config_migrator", "ncm_config_app");
    assertThat(queryForString("SELECT nspowner::regrole FROM pg_namespace WHERE nspname = 'ncm'"))
        .isEqualTo("ncm_migrator");
  }

  @Test
  void AC16_appConnectsAsNcmApp() {
    assertThat(queryForString("SELECT current_user")).isEqualTo("ncm_app");
  }

  @Test
  void AC16_flywayRunsAsNcmMigrator() {
    assertThat(flyway.info().applied())
        .isNotEmpty()
        .extracting(MigrationInfo::getInstalledBy)
        .containsOnly("ncm_migrator");
  }

  @Test
  void AC16_appReadsAndWritesRows() {
    Long id =
        jdbcTemplate.queryForObject(
            "INSERT INTO test_row (name) VALUES ('first') RETURNING id", Long.class);

    assertThat(jdbcTemplate.update("UPDATE test_row SET name = 'second' WHERE id = ?", id))
        .isEqualTo(1);
    assertThat(
            jdbcTemplate.queryForObject("SELECT name FROM test_row WHERE id = ?", String.class, id))
        .isEqualTo("second");
    assertThat(jdbcTemplate.update("DELETE FROM test_row WHERE id = ?", id)).isEqualTo(1);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "CREATE TABLE forbidden (id bigint)",
        "CREATE TABLE public.forbidden (id bigint)",
        "CREATE TEMPORARY TABLE forbidden (id bigint)"
      })
  void AC16_appCannotCreateTables(String statement) {
    assertDenied(statement, "permission denied");
  }

  @Test
  void AC16_appCannotDropTables() {
    assertDenied("DROP TABLE test_row", "must be owner of table test_row");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "SELECT * FROM flyway_schema_history",
        "INSERT INTO flyway_schema_history SELECT * FROM flyway_schema_history",
        "UPDATE flyway_schema_history SET success = false",
        "DELETE FROM flyway_schema_history"
      })
  void appCannotAccessMigrationHistory(String statement) {
    assertDenied(statement, "permission denied for table flyway_schema_history");
  }

  private void assertDenied(String statement, String reason) {
    assertThatThrownBy(() -> jdbcTemplate.execute(statement))
        .rootCause()
        .hasMessageContaining(reason);
  }

  private String queryForString(String query) {
    return jdbcTemplate.queryForObject(query, String.class);
  }
}
