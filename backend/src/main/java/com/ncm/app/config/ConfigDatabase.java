package com.ncm.app.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The separate {@code ncm_config} database, which holds External Service Keys (spec A1.3 §3.2). It
 * is deliberately not a {@code DataSource} bean, so the main database keeps Spring Boot's
 * auto-configuration and nothing else can pick this connection up by type.
 */
public final class ConfigDatabase implements AutoCloseable {

  private static final String APP_USER = "ncm_config_app";
  private static final String SCHEMA = "config";
  private static final int MAXIMUM_CONNECTIONS = 2;

  private final HikariDataSource dataSource;
  private final JdbcClient jdbcClient;

  ConfigDatabase(String url, String appPassword) {
    HikariConfig config = new HikariConfig();
    config.setPoolName("ncm-config");
    config.setJdbcUrl(url);
    config.setUsername(APP_USER);
    config.setPassword(appPassword);
    config.setSchema(SCHEMA);
    config.setMaximumPoolSize(MAXIMUM_CONNECTIONS);
    // Errors must not quote stored values, because they are logged (see application.yml).
    config.addDataSourceProperty("logServerErrorDetail", "false");
    this.dataSource = new HikariDataSource(config);
    this.jdbcClient = JdbcClient.create(dataSource);
  }

  public JdbcClient jdbcClient() {
    return jdbcClient;
  }

  @Override
  public void close() {
    dataSource.close();
  }
}
