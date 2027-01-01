package com.ncm.app.config;

import java.util.Map;
import java.util.stream.Stream;
import org.flywaydb.core.Flyway;

/**
 * Entry point of the {@code migrate} deployment step (decision 0002). It applies the migrations of
 * both databases and exits, without starting Spring, so no scheduled job or startup work ever runs
 * with a migrator password.
 *
 * <p>The schema names are also set in {@code application.yml} and {@code ConfigDatabase}; keep them
 * in step.
 */
public final class DatabaseMigration {

  private static final Database NCM = new Database("ncm_migrator", "ncm", "classpath:db/migration");
  private static final Database NCM_CONFIG =
      new Database("ncm_config_migrator", "config", "classpath:db/config-migration");

  private DatabaseMigration() {}

  /** Reads every setting before migrating, so a missing one changes nothing. */
  public static void main(String[] args) {
    Flyway ncm = ncmFlyway(requiredEnv("NCM_DB_URL"), requiredEnv("NCM_MIGRATOR_PASSWORD"));
    Flyway config =
        configFlyway(requiredEnv("NCM_CONFIG_DB_URL"), requiredEnv("NCM_CONFIG_MIGRATOR_PASSWORD"));
    ncm.migrate();
    config.migrate();
  }

  /** Flyway for the {@code ncm} database. Tests add their own migration locations. */
  public static Flyway ncmFlyway(String url, String migratorPassword, String... extraLocations) {
    return flyway(NCM, url, migratorPassword, extraLocations);
  }

  /** Flyway for the {@code ncm_config} database. Tests add their own migration locations. */
  public static Flyway configFlyway(String url, String migratorPassword, String... extraLocations) {
    return flyway(NCM_CONFIG, url, migratorPassword, extraLocations);
  }

  private static Flyway flyway(
      Database database, String url, String migratorPassword, String... extraLocations) {
    return Flyway.configure()
        // Errors must not quote stored values, because they are logged (see application.yml).
        .jdbcProperties(Map.of("logServerErrorDetail", "false"))
        .dataSource(url, database.migrator(), migratorPassword)
        .defaultSchema(database.schema())
        .locations(withExtra(database.migrations(), extraLocations))
        // Email template migrations hold Mustache, which Flyway would mistake for its placeholders.
        .placeholderReplacement(false)
        .load();
  }

  private static String[] withExtra(String location, String... extraLocations) {
    return Stream.concat(Stream.of(location), Stream.of(extraLocations)).toArray(String[]::new);
  }

  private static String requiredEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Environment variable " + name + " is not set");
    }
    return value;
  }

  private record Database(String migrator, String schema, String migrations) {}
}
