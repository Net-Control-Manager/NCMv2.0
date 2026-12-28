package com.ncm.app.service.externalservicekey;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * AES-256-GCM encryption of External Service Keys (spec A1.3 §7.2). The key name is bound to its
 * ciphertext as associated data, so a value copied to another key's row fails to decrypt.
 */
@Component
class KeyEncryption {

  private static final String ALGORITHM = "AES";
  private static final String TRANSFORMATION = "AES/GCM/NoPadding";
  private static final int KEY_BYTES = 32;
  private static final int NONCE_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final String INVALID_KEY =
      "NCM_CONFIG_ENCRYPTION_KEY must be 32 random bytes, base64-encoded";

  private final SecretKeySpec encryptionKey;
  private final SecureRandom random = new SecureRandom();

  KeyEncryption(@Value("${ncm.config-database.encryption-key}") String base64Key) {
    this.encryptionKey = new SecretKeySpec(decodeKey(base64Key), ALGORITHM);
  }

  EncryptedValue encrypt(String keyName, String plainText) {
    byte[] nonce = new byte[NONCE_BYTES];
    random.nextBytes(nonce);
    byte[] ciphertext =
        run(Cipher.ENCRYPT_MODE, keyName, nonce, plainText.getBytes(StandardCharsets.UTF_8));
    return new EncryptedValue(nonce, ciphertext);
  }

  /** Fails if the ciphertext, nonce or key name was changed after encryption. */
  String decrypt(String keyName, EncryptedValue encrypted) {
    byte[] plainText = run(Cipher.DECRYPT_MODE, keyName, encrypted.nonce(), encrypted.ciphertext());
    return new String(plainText, StandardCharsets.UTF_8);
  }

  private byte[] run(int mode, String keyName, byte[] nonce, byte[] input) {
    try {
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(mode, encryptionKey, new GCMParameterSpec(TAG_BITS, nonce));
      cipher.updateAAD(keyName.getBytes(StandardCharsets.UTF_8));
      return cipher.doFinal(input);
    } catch (GeneralSecurityException exception) {
      throw new IllegalStateException(
          "External Service Key " + keyName + " could not be encrypted or decrypted", exception);
    }
  }

  private static byte[] decodeKey(String base64Key) {
    byte[] key;
    try {
      key = Base64.getDecoder().decode(base64Key.strip());
    } catch (IllegalArgumentException exception) {
      // The cause is left out: its message can quote part of the key.
      throw new IllegalStateException(INVALID_KEY);
    }
    if (key.length != KEY_BYTES) {
      throw new IllegalStateException(INVALID_KEY);
    }
    return key;
  }

  record EncryptedValue(byte[] nonce, byte[] ciphertext) {}
}
