package com.ncm.app.service.externalservicekey;

import com.ncm.app.config.SecretEncryption;
import com.ncm.app.config.SecretEncryption.EncryptedValue;
import com.ncm.app.dao.ExternalServiceKeyRepository;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.ExternalServiceKeyStatusResponse;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.StoredExternalServiceKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * The only way to read or change External Service Keys (spec A1.3 §3.2). Keeping every access here
 * lets A2.1 add the Admin check in one place, and a "recent 2FA" check can follow there later.
 *
 * <p>No {@code @Transactional}: the keys live in {@code ncm_config}, and each write is one
 * statement.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalServiceKeyService {

  static final String KEY_MISSING = "EXTERNAL_SERVICE_KEY_MISSING";
  static final String KEY_BLANK = "EXTERNAL_SERVICE_KEY_BLANK";
  static final String KEY_INVALID = "EXTERNAL_SERVICE_KEY_INVALID";

  private final ExternalServiceKeyRepository externalServiceKeyRepository;
  private final SecretEncryption externalServiceKeyEncryption;

  /** Stores the key encrypted and audits the change (A1.3 AC4, AC7). Takes effect at once (AC6). */
  public void updateKey(ExternalServiceKeyName name, SecretValue value) {
    if (value.value().isBlank()) {
      throw new BusinessRuleException(KEY_BLANK, "An External Service Key can't be blank.");
    }
    if (value.value().chars().anyMatch(Character::isISOControl)) {
      throw new BusinessRuleException(
          KEY_INVALID, "An External Service Key can't contain line breaks or control characters.");
    }
    EncryptedValue encrypted = externalServiceKeyEncryption.encrypt(name.name(), value.value());
    externalServiceKeyRepository.saveKeyAndAuditRow(
        new StoredExternalServiceKey(
            name.name(), encrypted.nonce(), encrypted.ciphertext(), Instant.now()));
    log.info("External Service Key {} updated", name);
  }

  /** Reads the current value on every call, so a changed key needs no restart (A1.3 AC6). */
  public SecretValue requireKeyValue(ExternalServiceKeyName name) {
    StoredExternalServiceKey stored =
        externalServiceKeyRepository
            .findKey(name.name())
            .orElseThrow(() ->
                new BusinessRuleException(
                    KEY_MISSING, "External Service Key " + name + " is not set."));
    EncryptedValue encrypted = new EncryptedValue(stored.nonce(), stored.ciphertext());
    return new SecretValue(externalServiceKeyEncryption.decrypt(stored.keyName(), encrypted));
  }

  /** Lists every allowed key with whether it is set, never its value (A1.3 AC7). */
  public List<ExternalServiceKeyStatusResponse> listKeyStatuses() {
    Map<String, StoredExternalServiceKey> storedByName =
        externalServiceKeyRepository.findAllKeys().stream()
            .collect(Collectors.toMap(StoredExternalServiceKey::keyName, Function.identity()));
    return Arrays.stream(ExternalServiceKeyName.values())
        .map(name -> keyStatus(name, storedByName.get(name.name())))
        .toList();
  }

  private static ExternalServiceKeyStatusResponse keyStatus(
      ExternalServiceKeyName name, StoredExternalServiceKey stored) {
    if (stored == null) {
      return new ExternalServiceKeyStatusResponse(name, false, null);
    }
    return new ExternalServiceKeyStatusResponse(name, true, stored.updatedAt());
  }
}
