package com.ncm.app.service.externalservicekey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ncm.app.config.SecretEncryption;
import com.ncm.app.dao.ExternalServiceKeyRepository;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.ExternalServiceKeyStatusResponse;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.StoredExternalServiceKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ExternalServiceKeyServiceTest {

  private final ExternalServiceKeyRepository repository = mock(ExternalServiceKeyRepository.class);
  private final ExternalServiceKeyService service =
      new ExternalServiceKeyService(
          repository,
          new SecretEncryption(
              "NCM_CONFIG_ENCRYPTION_KEY", Base64.getEncoder().encodeToString(new byte[32])));

  @Test
  void requireKeyValueFailsWithCodeWhenKeyIsNotSet() {
    when(repository.findKey("SMTP2GO_API_KEY")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.requireKeyValue(ExternalServiceKeyName.SMTP2GO_API_KEY))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EXTERNAL_SERVICE_KEY_MISSING");
  }

  @Test
  void updateKeyRejectsABlankValue() {
    assertThatThrownBy(
            () -> service.updateKey(ExternalServiceKeyName.SMTP2GO_API_KEY, new SecretValue("  ")))
        .isInstanceOf(BusinessRuleException.class)
        .extracting("code")
        .isEqualTo("EXTERNAL_SERVICE_KEY_BLANK");
    verify(repository, never()).saveKeyAndAuditRow(any(), any());
  }

  @Test
  void updateKeyRefusesAControlCharacterWithoutQuotingTheValue() {
    assertThatThrownBy(() ->
            service.updateKey(
                ExternalServiceKeyName.SMTP2GO_API_KEY, new SecretValue("api-pasted\n")))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageNotContaining("api-pasted")
        .extracting("code")
        .isEqualTo("EXTERNAL_SERVICE_KEY_INVALID");
    verify(repository, never()).saveKeyAndAuditRow(any(), any());
  }

  @Test
  void AC7_listsEveryAllowedKeyWithoutItsValue() {
    Instant updatedAt = Instant.parse("2026-12-28T12:00:00Z");
    when(repository.findAllKeys())
        .thenReturn(
            List.of(
                new StoredExternalServiceKey(
                    "SMTP2GO_API_KEY", new byte[12], new byte[16], updatedAt)));

    assertThat(service.listKeyStatuses())
        .containsExactly(
            new ExternalServiceKeyStatusResponse(
                ExternalServiceKeyName.SMTP2GO_API_KEY, true, updatedAt),
            new ExternalServiceKeyStatusResponse(
                ExternalServiceKeyName.SMTP2GO_SENDER_ADDRESS, false, null),
            new ExternalServiceKeyStatusResponse(
                ExternalServiceKeyName.TOMTOM_API_KEY, false, null),
            new ExternalServiceKeyStatusResponse(
                ExternalServiceKeyName.WHAT3WORDS_API_KEY, false, null));
  }

  @Test
  void AC7_secretValueIsMaskedInText() {
    assertThat(new SecretValue("api-test-value")).hasToString("SecretValue[****]");
  }
}
