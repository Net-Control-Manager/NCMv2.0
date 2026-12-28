package com.ncm.app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ConfigDatabaseConfiguration {

  /** Spring closes the pool on shutdown, because {@link ConfigDatabase} is AutoCloseable. */
  @Bean
  ConfigDatabase configDatabase(
      @Value("${ncm.config-database.url}") String url,
      @Value("${ncm.config-database.password}") String appPassword) {
    return new ConfigDatabase(url, appPassword);
  }
}
