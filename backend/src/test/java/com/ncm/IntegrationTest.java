package com.ncm;

import java.util.UUID;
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
              MountableFile.forHostPath("../docker/postgres/init"), "/docker-entrypoint-initdb.d");

  static {
    POSTGRES.start();
  }

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("NCM_DB_URL", IntegrationTest::ncmDatabaseUrl);
    registry.add("NCM_MIGRATOR_PASSWORD", () -> MIGRATOR_PASSWORD);
    registry.add("NCM_APP_PASSWORD", () -> APP_PASSWORD);
  }

  private static String ncmDatabaseUrl() {
    return "jdbc:postgresql://%s:%d/ncm"
        .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT));
  }

  private static DockerImageName postgresImage() {
    YamlPropertiesFactoryBean composeFile = new YamlPropertiesFactoryBean();
    composeFile.setResources(new FileSystemResource("../docker-compose.yml"));
    String image = composeFile.getObject().getProperty("services.postgres.image");
    return DockerImageName.parse(image).asCompatibleSubstituteFor("postgres");
  }
}
