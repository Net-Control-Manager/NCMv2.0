package com.ncm.app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One encryption key per kind of secret, so one leaked key doesn't open the other kind. The app
 * doesn't start without a valid value for each (ARCHITECTURE §8.1). Inject them by name.
 */
@Configuration
class SecretEncryptionConfiguration {

  @Bean
  SecretEncryption externalServiceKeyEncryption(
      @Value("${ncm.config-database.encryption-key}") String base64Key) {
    return new SecretEncryption("NCM_CONFIG_ENCRYPTION_KEY", base64Key);
  }

  @Bean
  SecretEncryption totpEncryption(@Value("${ncm.totp.encryption-key}") String base64Key) {
    return new SecretEncryption("NCM_TOTP_ENCRYPTION_KEY", base64Key);
  }
}
