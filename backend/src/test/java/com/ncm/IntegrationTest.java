package com.ncm;

import com.ncm.app.config.DatabaseMigration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.FileSystemResource;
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

  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer(postgresImage())
          .withDatabaseName("postgres")
          .withUsername("postgres")
          .withPassword(UUID.randomUUID().toString())
          .withEnv("NCM_MIGRATOR_PASSWORD", MIGRATOR_PASSWORD)
          .withEnv("NCM_APP_PASSWORD", APP_PASSWORD)
          .withCopyFileToContainer(
              MountableFile.forHostPath(REPOSITORY_ROOT.resolve("docker/postgres/init")),
              "/docker-entrypoint-initdb.d");

  private static final String TEST_MIGRATIONS = "classpath:db/testmigration";

  static {
    POSTGRES.start();
    ncmFlyway().migrate();
  }

  /** The same Flyway setup the {@code migrate} step uses, plus the test-only migrations. */
  protected static Flyway ncmFlyway() {
    return DatabaseMigration.ncmFlyway(ncmDatabaseUrl(), MIGRATOR_PASSWORD, TEST_MIGRATIONS);
  }

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("NCM_DB_URL", IntegrationTest::ncmDatabaseUrl);
    registry.add("NCM_APP_PASSWORD", () -> APP_PASSWORD);
  }

  private static String ncmDatabaseUrl() {
    return "jdbc:postgresql://%s:%d/ncm"
        .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT));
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
