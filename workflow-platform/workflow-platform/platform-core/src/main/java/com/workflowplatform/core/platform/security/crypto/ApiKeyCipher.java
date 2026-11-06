package com.workflowplatform.core.platform.security.crypto;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Mã hoá / giải mã API key trước khi lưu DB.
 *
 * <p>Format lưu DB: base64( iv[12 bytes] || ciphertext || tag[16 bytes] ) Thuật toán: AES-256-GCM.
 * Key: lấy từ {@code platform.security.encryption.key} (base64).
 */
@Component
public class ApiKeyCipher {

  private static final String ALGORITHM = "AES/GCM/NoPadding";
  private static final int GCM_IV_BYTES = 12;
  private static final int GCM_TAG_BITS = 128;

  private final byte[] key;
  private final SecureRandom random = new SecureRandom();

  public ApiKeyCipher(@Value("${platform.security.encryption.key:}") String base64Key) {
    if (base64Key == null || base64Key.isBlank()) {
      throw new IllegalStateException(
          "platform.security.encryption.key is required for API-key encryption");
    }
    byte[] decoded;
    try {
      decoded = Base64.getDecoder().decode(base64Key.trim());
    } catch (IllegalArgumentException ex) {
      throw new IllegalStateException("platform.security.encryption.key is not valid base64", ex);
    }
    if (decoded.length != 32) {
      throw new IllegalStateException(
          "Encryption key must decode to 32 bytes (AES-256), got " + decoded.length);
    }
    this.key = decoded;
  }

  /**
   * @return base64(iv||ciphertext) hoặc null nếu input blank.
   */
  public String encrypt(String plaintext) {
    if (plaintext == null || plaintext.isBlank()) return null;
    try {
      byte[] iv = new byte[GCM_IV_BYTES];
      random.nextBytes(iv);

      Cipher cipher = Cipher.getInstance(ALGORITHM);
      cipher.init(
          Cipher.ENCRYPT_MODE,
          new SecretKeySpec(key, "AES"),
          new GCMParameterSpec(GCM_TAG_BITS, iv));

      byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
      byte[] combined = new byte[iv.length + ct.length];
      System.arraycopy(iv, 0, combined, 0, iv.length);
      System.arraycopy(ct, 0, combined, iv.length, ct.length);

      return Base64.getEncoder().encodeToString(combined);
    } catch (Exception ex) {
      throw new IllegalStateException("API_KEY_ENCRYPT_FAILED", ex);
    }
  }

  /**
   * @return plaintext hoặc null nếu input blank / không giải mã được.
   */
  public String decrypt(String ciphertextB64) {
    if (ciphertextB64 == null || ciphertextB64.isBlank()) return null;
    try {
      byte[] combined = Base64.getDecoder().decode(ciphertextB64);
      if (combined.length <= GCM_IV_BYTES) {
        throw new IllegalArgumentException("Ciphertext too short");
      }
      byte[] iv = new byte[GCM_IV_BYTES];
      byte[] ct = new byte[combined.length - GCM_IV_BYTES];
      System.arraycopy(combined, 0, iv, 0, GCM_IV_BYTES);
      System.arraycopy(combined, GCM_IV_BYTES, ct, 0, ct.length);

      Cipher cipher = Cipher.getInstance(ALGORITHM);
      cipher.init(
          Cipher.DECRYPT_MODE,
          new SecretKeySpec(key, "AES"),
          new GCMParameterSpec(GCM_TAG_BITS, iv));

      return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
    } catch (Exception ex) {
      throw new IllegalStateException("API_KEY_DECRYPT_FAILED", ex);
    }
  }
}
