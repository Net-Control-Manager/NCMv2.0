package com.ncm.app.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SecretEncryptionConfigurationTest {

  private static final String VALID_KEY = Base64.getEncoder().encodeToString(new byte[32]);

  private final ApplicationContextRunner app =
      new ApplicationContextRunner()
          .withUserConfiguration(SecretEncryptionConfiguration.class)
          .withPropertyValues("ncm.config-database.encryption-key=" + VALID_KEY);

  @Test
  void AC10_startsWithAValidTotpKey() {
    app.withPropertyValues("ncm.totp.encryption-key=" + VALID_KEY)
        .run(context -> assertThat(context).hasNotFailed());
  }

  /** The second value is the placeholder in .env.example. */
  @ParameterizedTest
  @ValueSource(strings = {"", "change-me-generate-another-with-openssl", "c2hvcnQ="})
  void AC10_refusesToStartWithoutAValidTotpKey(String key) {
    app.withPropertyValues("ncm.totp.encryption-key=" + key)
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessage("NCM_TOTP_ENCRYPTION_KEY must be 32 random bytes, base64-encoded"));
  }
}
