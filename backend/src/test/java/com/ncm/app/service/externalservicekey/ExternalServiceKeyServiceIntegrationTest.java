package com.ncm.app.service.externalservicekey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;

@ExtendWith(OutputCaptureExtension.class)
class ExternalServiceKeyServiceIntegrationTest extends IntegrationTest {

  private static final ExternalServiceKeyName KEY = ExternalServiceKeyName.SMTP2GO_API_KEY;

  private final ExternalServiceKeyService service;
  private final JdbcClient configJdbc;

  @Autowired
  ExternalServiceKeyServiceIntegrationTest(
      ExternalServiceKeyService service, ConfigDatabase configDatabase) {
    this.service = service;
    this.configJdbc = configDatabase.jdbcClient();
  }

  @Test
  void AC4_storesTheValueEncryptedNeverInPlainText(CapturedOutput log) {
    service.updateKey(KEY, new SecretValue("api-plain-text-check"));

    byte[] stored =
        configJdbc
            .sql("SELECT ciphertext FROM external_service_key WHERE key_name = ?")
            .param(KEY.name())
            .query(byte[].class)
            .single();
    assertThat(new String(stored, StandardCharsets.ISO_8859_1))
        .doesNotContain("api-plain-text-check");
    assertThat(log.getOut())
        .contains("External Service Key SMTP2GO_API_KEY updated")
        .doesNotContain("api-plain-text-check");
  }

  @Test
  void AC6_nextReadReturnsTheUpdatedValueWithoutRestart() {
    service.updateKey(KEY, new SecretValue("api-first"));
    assertThat(service.requireKeyValue(KEY).value()).isEqualTo("api-first");

    service.updateKey(KEY, new SecretValue("api-second"));
    assertThat(service.requireKeyValue(KEY).value()).isEqualTo("api-second");
  }

  @Test
  void AC7_everyChangeWritesAnAuditRowWithoutTheValue() {
    int before = auditRowCount();

    service.updateKey(KEY, new SecretValue("api-audit-one"));
    service.updateKey(KEY, new SecretValue("api-audit-two"));

    assertThat(auditRowCount()).isEqualTo(before + 2);
    assertThat(
            configJdbc
                .sql("SELECT column_name FROM information_schema.columns WHERE table_name = ?")
                .param("external_service_key_change")
                .query(String.class)
                .list())
        .containsExactlyInAnyOrder("id", "key_name", "changed_at");
  }

  @Test
  void AC7_auditRowsCannotBeChangedOrDeleted() {
    service.updateKey(KEY, new SecretValue("api-audit-locked"));

    assertThatThrownBy(() -> configJdbc.sql("DELETE FROM external_service_key_change").update())
        .rootCause()
        .hasMessageContaining("permission denied for table external_service_key_change");
    assertThatThrownBy(() ->
            configJdbc.sql("UPDATE external_service_key_change SET key_name = 'other'").update())
        .rootCause()
        .hasMessageContaining("permission denied for table external_service_key_change");
  }

  private int auditRowCount() {
    return configJdbc
        .sql("SELECT count(*) FROM external_service_key_change WHERE key_name = ?")
        .param(KEY.name())
        .query(Integer.class)
        .single();
  }
}
