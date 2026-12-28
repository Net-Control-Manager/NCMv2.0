package com.ncm.app.config;

import java.util.stream.Stream;
import org.flywaydb.core.Flyway;

/**
 * Entry point of the {@code migrate} deployment step (decision 0002). It applies the database
 * migrations and exits, without starting Spring, so no scheduled job or startup work ever runs with
 * the migrator password.
 *
 * <p>The schema and migrator user are also named in {@code application.yml}; keep them in step.
 */
public final class DatabaseMigration {

  private static final String NCM_SCHEMA = "ncm";
  private static final String NCM_MIGRATOR = "ncm_migrator";
  private static final String NCM_MIGRATIONS = "classpath:db/migration";

  private DatabaseMigration() {}

  public static void main(String[] args) {
    ncmFlyway(requiredEnv("NCM_DB_URL"), requiredEnv("NCM_MIGRATOR_PASSWORD")).migrate();
  }

  /** Flyway for the {@code ncm} database. Tests add their own migration locations. */
  public static Flyway ncmFlyway(String url, String migratorPassword, String... extraLocations) {
    return Flyway.configure()
        .dataSource(url, NCM_MIGRATOR, migratorPassword)
        .defaultSchema(NCM_SCHEMA)
        .locations(withExtra(NCM_MIGRATIONS, extraLocations))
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
}
