package com.ncm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.app.config.ConfigDatabase;
import java.sql.DriverManager;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Spec A1.3 §3.2: External Service Keys live in their own database, with their own logins. */
class ConfigDatabaseIntegrationTest extends IntegrationTest {

  private final JdbcClient configJdbc;
  private final Environment environment;

  @Autowired
  ConfigDatabaseIntegrationTest(ConfigDatabase configDatabase, Environment environment) {
    this.configJdbc = configDatabase.jdbcClient();
    this.environment = environment;
  }

  @Test
  void AC2_configMigrationsRunAsConfigMigrator() {
    assertThat(configFlyway().info().applied())
        .extracting(MigrationInfo::getInstalledBy)
        .isNotEmpty()
        .containsOnly("ncm_config_migrator");
  }

  @Test
  void AC3_ncmAppCannotConnectToConfigDatabase() {
    assertThatThrownBy(
            () -> DriverManager.getConnection(configDatabaseUrl(), "ncm_app", appPassword()))
        .hasMessageContaining("permission denied for database \"ncm_config\"");
  }

  @Test
  void AC3_appConnectsAsConfigAppInConfigSchema() {
    assertThat(configJdbc.sql("SELECT current_user").query(String.class).single())
        .isEqualTo("ncm_config_app");
    assertThat(configJdbc.sql("SELECT current_schema()").query(String.class).single())
        .isEqualTo("config");
  }

  @Test
  void AC3_configAppReadsAndWritesRows() {
    Long id =
        configJdbc
            .sql("INSERT INTO config_test_row (name) VALUES ('first') RETURNING id")
            .query(Long.class)
            .single();

    assertThat(
            configJdbc
                .sql("UPDATE config_test_row SET name = 'second' WHERE id = ?")
                .param(id)
                .update())
        .isEqualTo(1);
    assertThat(configJdbc.sql("DELETE FROM config_test_row WHERE id = ?").param(id).update())
        .isEqualTo(1);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "CREATE TABLE forbidden (id bigint)",
        "CREATE TABLE public.forbidden (id bigint)",
        "DROP TABLE config_test_row",
        "SELECT * FROM flyway_schema_history"
      })
  void AC3_configAppCannotChangeSchemaOrReadHistory(String statement) {
    assertThatThrownBy(() -> configJdbc.sql(statement).update())
        .rootCause()
        .hasMessageMatching("(?s)ERROR: (permission denied|must be owner of table) .*");
  }

  @Test
  void AC3_runningAppHasNoMigratorPassword() {
    assertThat(environment.containsProperty("NCM_MIGRATOR_PASSWORD")).isFalse();
    assertThat(environment.containsProperty("NCM_CONFIG_MIGRATOR_PASSWORD")).isFalse();
  }
}
