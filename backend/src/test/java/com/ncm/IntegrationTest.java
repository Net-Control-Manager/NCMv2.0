package com.ncm;

import com.ncm.app.config.DatabaseMigration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * Base for every test that needs the running application. All subclasses share one database
 * container and one application context.
 *
 * <p>The database is set up like the real one: same image, same init scripts, same environment
 * variables. {@code @ServiceConnection} is avoided because it would also replace Flyway's own
 * login.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTest {

  private static final String COMPOSE_FILE = "docker-compose.yml";
  private static final Path REPOSITORY_ROOT = repositoryRoot();

  private static final String MIGRATOR_PASSWORD = UUID.randomUUID().toString();
  private static final String APP_PASSWORD = UUID.randomUUID().toString();
  private static final String CONFIG_MIGRATOR_PASSWORD = UUID.randomUUID().toString();
  private static final String CONFIG_APP_PASSWORD = UUID.randomUUID().toString();
  private static final String ENCRYPTION_KEY = randomEncryptionKey();
  private static final String TOTP_ENCRYPTION_KEY = randomEncryptionKey();
  private static final String FIRST_ADMIN_PASSWORD = UUID.randomUUID().toString();

  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer(postgresImage())
          .withDatabaseName("postgres")
          .withUsername("postgres")
          .withPassword(UUID.randomUUID().toString())
          .withEnv("NCM_MIGRATOR_PASSWORD", MIGRATOR_PASSWORD)
          .withEnv("NCM_APP_PASSWORD", APP_PASSWORD)
          .withEnv("NCM_CONFIG_MIGRATOR_PASSWORD", CONFIG_MIGRATOR_PASSWORD)
          .withEnv("NCM_CONFIG_APP_PASSWORD", CONFIG_APP_PASSWORD)
          .withCopyFileToContainer(
              MountableFile.forHostPath(REPOSITORY_ROOT.resolve("docker/postgres/init")),
              "/docker-entrypoint-initdb.d");

  private static final String OLDER_DATABASE = "older_ncm";
  private static final String TEST_MIGRATIONS = "classpath:db/testmigration";
  private static final String CONFIG_TEST_MIGRATIONS = "classpath:db/config-testmigration";

  static {
    POSTGRES.start();
    ncmFlyway().migrate();
    configFlyway().migrate();
  }

  /** The same Flyway setup the {@code migrate} step uses, plus the test-only migrations. */
  protected static Flyway ncmFlyway() {
    return DatabaseMigration.ncmFlyway(ncmDatabaseUrl(), MIGRATOR_PASSWORD, TEST_MIGRATIONS);
  }

  /**
   * The same Flyway setup the {@code migrate} step uses for {@code ncm_config}, plus test-only
   * migrations.
   */
  protected static Flyway configFlyway() {
    return DatabaseMigration.configFlyway(
        configDatabaseUrl(), CONFIG_MIGRATOR_PASSWORD, CONFIG_TEST_MIGRATIONS);
  }

  /**
   * The {@code migrate} step for a second, empty database, up to this version. For tests of what a
   * migration does with older data: NCM's own database already has all migrations.
   */
  protected static Flyway olderDatabaseFlyway(String version) {
    Flyway flyway = DatabaseMigration.ncmFlyway(databaseUrl(OLDER_DATABASE), MIGRATOR_PASSWORD);
    return Flyway.configure()
        .configuration(flyway.getConfiguration())
        .target(version)
        .cleanDisabled(false)
        .load();
  }

  /** What the init script does for {@code ncm}. The app itself never uses this database. */
  protected static void createOlderDatabase() {
    asSuperuser("ncm").execute("CREATE DATABASE " + OLDER_DATABASE);
    JdbcTemplate superuser = asSuperuser(OLDER_DATABASE);
    superuser.execute("CREATE EXTENSION postgis");
    superuser.execute("CREATE SCHEMA ncm AUTHORIZATION ncm_migrator");
    superuser.execute(
        "ALTER ROLE ncm_migrator IN DATABASE " + OLDER_DATABASE + " SET search_path = ncm, public");
  }

  protected static void dropOlderDatabase() {
    asSuperuser("ncm").execute("DROP DATABASE " + OLDER_DATABASE + " WITH (FORCE)");
  }

  /**
   * After adding thousands of rows at once. PostgreSQL otherwise plans for the few rows that were
   * there before, until it notices the new ones by itself, as it does within a minute.
   */
  protected static void countRowsForPlanning() {
    asSuperuser("ncm")
        .execute(
            "ANALYZE ncm.ncm_group, ncm.group_manager, ncm.group_type, ncm.user_account,"
                + " ncm.station");
  }

  private static JdbcTemplate asSuperuser(String database) {
    return new JdbcTemplate(
        new DriverManagerDataSource(
            databaseUrl(database), POSTGRES.getUsername(), POSTGRES.getPassword()));
  }

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("NCM_DB_URL", IntegrationTest::ncmDatabaseUrl);
    registry.add("NCM_APP_PASSWORD", () -> APP_PASSWORD);
    registry.add("NCM_CONFIG_DB_URL", IntegrationTest::configDatabaseUrl);
    registry.add("NCM_CONFIG_APP_PASSWORD", () -> CONFIG_APP_PASSWORD);
    registry.add("NCM_CONFIG_ENCRYPTION_KEY", () -> ENCRYPTION_KEY);
    registry.add("NCM_TOTP_ENCRYPTION_KEY", () -> TOTP_ENCRYPTION_KEY);
    registry.add("ncm.fcc-licenses.base-url", FccStandIn::url);
    registry.add("ncm.tomtom.base-url", GeocodingStandIn::url);
    registry.add("ncm.what3words.base-url", GeocodingStandIn::url);
    registry.add("NCM_DOMAIN", () -> "ncm.example.com");
    registry.add("NCM_FIRST_ADMIN_EMAIL", () -> "first-admin@example.com");
    registry.add("NCM_FIRST_ADMIN_PASSWORD", () -> FIRST_ADMIN_PASSWORD);
  }

  private static String randomEncryptionKey() {
    byte[] key = new byte[32];
    new SecureRandom().nextBytes(key);
    return Base64.getEncoder().encodeToString(key);
  }

  /** The main app login, for tests that prove what it may not reach. */
  protected static String appPassword() {
    return APP_PASSWORD;
  }

  protected static String configDatabaseUrl() {
    return databaseUrl("ncm_config");
  }

  private static String ncmDatabaseUrl() {
    return databaseUrl("ncm");
  }

  private static String databaseUrl(String database) {
    return "jdbc:postgresql://%s:%d/%s"
        .formatted(
            POSTGRES.getHost(),
            POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT),
            database);
  }

  /**
   * Finds the repository root from the working directory, which is {@code backend/} under Maven but
   * often the root itself in an IDE.
   */
  private static Path repositoryRoot() {
    for (Path folder = Path.of("").toAbsolutePath(); folder != null; folder = folder.getParent()) {
      if (Files.exists(folder.resolve(COMPOSE_FILE))) {
        return folder;
      }
    }
    throw new IllegalStateException(COMPOSE_FILE + " not found in the working directory or above");
  }

  private static DockerImageName postgresImage() {
    YamlPropertiesFactoryBean composeFile = new YamlPropertiesFactoryBean();
    composeFile.setResources(new FileSystemResource(REPOSITORY_ROOT.resolve(COMPOSE_FILE)));
    String image = composeFile.getObject().getProperty("services.postgres.image");
    return DockerImageName.parse(image).asCompatibleSubstituteFor("postgres");
  }
}
