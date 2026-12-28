package com.ncm.app.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.app.config.SecretEncryption.EncryptedValue;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SecretEncryptionTest {

  private static final String VARIABLE = "NCM_TEST_KEY";
  private static final String KEY_NAME = "SMTP2GO_API_KEY";
  private static final String VALUE = "api-test-value";

  private final SecretEncryption secretEncryption =
      new SecretEncryption(VARIABLE, base64OfLength(32));

  @Test
  void AC4_decryptsWhatItEncrypted() {
    EncryptedValue encrypted = secretEncryption.encrypt(KEY_NAME, VALUE);

    assertThat(secretEncryption.decrypt(KEY_NAME, encrypted)).isEqualTo(VALUE);
  }

  @Test
  void AC4_ciphertextNeverContainsThePlainText() {
    EncryptedValue encrypted = secretEncryption.encrypt(KEY_NAME, VALUE);

    assertThat(new String(encrypted.ciphertext(), StandardCharsets.ISO_8859_1))
        .doesNotContain(VALUE);
  }

  @Test
  void AC4_usesANewNonceEveryTime() {
    EncryptedValue first = secretEncryption.encrypt(KEY_NAME, VALUE);
    EncryptedValue second = secretEncryption.encrypt(KEY_NAME, VALUE);

    assertThat(first.nonce()).isNotEqualTo(second.nonce());
    assertThat(first.ciphertext()).isNotEqualTo(second.ciphertext());
  }

  @Test
  void AC4_rejectsTamperedCiphertext() {
    EncryptedValue encrypted = secretEncryption.encrypt(KEY_NAME, VALUE);
    encrypted.ciphertext()[0] ^= 1;

    assertThatThrownBy(() -> secretEncryption.decrypt(KEY_NAME, encrypted))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageNotContaining(VALUE);
  }

  @Test
  void AC4_rejectsValueMovedToAnotherKey() {
    EncryptedValue encrypted = secretEncryption.encrypt(KEY_NAME, VALUE);

    assertThatThrownBy(() -> secretEncryption.decrypt("SMTP2GO_SENDER_ADDRESS", encrypted))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void AC4_rejectsADifferentEncryptionKey() {
    EncryptedValue encrypted = secretEncryption.encrypt(KEY_NAME, VALUE);
    SecretEncryption otherKey =
        new SecretEncryption(VARIABLE, Base64.getEncoder().encodeToString(new byte[32]));

    assertThatThrownBy(() -> otherKey.decrypt(KEY_NAME, encrypted))
        .isInstanceOf(IllegalStateException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "not base64 !", "c2hvcnQ="})
  void AC5_refusesAnInvalidEncryptionKey(String base64Key) {
    assertThatThrownBy(() -> new SecretEncryption(VARIABLE, base64Key))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("NCM_TEST_KEY must be 32 random bytes, base64-encoded");
  }

  @Test
  void AC5_refusesAKeyOfTheWrongLength() {
    assertThatThrownBy(() -> new SecretEncryption(VARIABLE, base64OfLength(16)))
        .isInstanceOf(IllegalStateException.class);
  }

  private static String base64OfLength(int bytes) {
    byte[] key = new byte[bytes];
    for (int i = 0; i < bytes; i++) {
      key[i] = (byte) (i + 1);
    }
    return Base64.getEncoder().encodeToString(key);
  }
}
