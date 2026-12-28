package com.ncm.app.config;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-GCM encryption of secrets that the app must be able to read again (spec A1.3 §7.2, spec
 * A2.1 AC10). The secret's name is bound to its ciphertext as associated data, so a value copied to
 * another secret's row fails to decrypt.
 */
public class SecretEncryption {

  private static final String ALGORITHM = "AES";
  private static final String TRANSFORMATION = "AES/GCM/NoPadding";
  private static final int KEY_BYTES = 32;
  private static final int NONCE_BYTES = 12;
  private static final int TAG_BITS = 128;

  private final SecretKeySpec encryptionKey;
  private final SecureRandom random = new SecureRandom();

  /**
   * @param variableName the environment variable the key comes from, for the error message
   */
  public SecretEncryption(String variableName, String base64Key) {
    this.encryptionKey = new SecretKeySpec(decodeKey(variableName, base64Key), ALGORITHM);
  }

  public EncryptedValue encrypt(String name, String plainText) {
    byte[] nonce = new byte[NONCE_BYTES];
    random.nextBytes(nonce);
    byte[] ciphertext =
        run(Cipher.ENCRYPT_MODE, name, nonce, plainText.getBytes(StandardCharsets.UTF_8));
    return new EncryptedValue(nonce, ciphertext);
  }

  /** Fails if the ciphertext, nonce or name was changed after encryption. */
  public String decrypt(String name, EncryptedValue encrypted) {
    byte[] plainText = run(Cipher.DECRYPT_MODE, name, encrypted.nonce(), encrypted.ciphertext());
    return new String(plainText, StandardCharsets.UTF_8);
  }

  private byte[] run(int mode, String name, byte[] nonce, byte[] input) {
    try {
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(mode, encryptionKey, new GCMParameterSpec(TAG_BITS, nonce));
      cipher.updateAAD(name.getBytes(StandardCharsets.UTF_8));
      return cipher.doFinal(input);
    } catch (GeneralSecurityException exception) {
      throw new IllegalStateException(
          "The secret " + name + " could not be encrypted or decrypted", exception);
    }
  }

  private static byte[] decodeKey(String variableName, String base64Key) {
    byte[] key;
    try {
      key = Base64.getDecoder().decode(base64Key.strip());
    } catch (IllegalArgumentException exception) {
      // The cause is left out: its message can quote part of the key.
      throw invalidKey(variableName);
    }
    if (key.length != KEY_BYTES) {
      throw invalidKey(variableName);
    }
    return key;
  }

  private static IllegalStateException invalidKey(String variableName) {
    return new IllegalStateException(variableName + " must be 32 random bytes, base64-encoded");
  }

  public record EncryptedValue(byte[] nonce, byte[] ciphertext) {}
}
