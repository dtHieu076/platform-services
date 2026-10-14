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
 * AES-256-GCM.
 *
 * <p>Ciphertext layout: base64( IV (12 bytes) || ciphertext || tag (16 bytes) ).
 *
 * <p>Key lấy từ `platform.security.encryption.key`, base64-decoded phải đúng 32 bytes.
 */
@Component
public class AesGcmCipherImpl implements AesGcmCipher {

  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final String ALGORITHM = "AES/GCM/NoPadding";

  private final SecretKeySpec key;
  private final SecureRandom random = new SecureRandom();

  public AesGcmCipherImpl(@Value("${platform.security.encryption.key}") String base64Key) {
    byte[] raw = Base64.getDecoder().decode(base64Key);
    if (raw.length != 32) {
      throw new IllegalStateException(
          "platform.security.encryption.key must decode to 32 bytes (AES-256). Got: " + raw.length);
    }
    this.key = new SecretKeySpec(raw, "AES");
  }

  @Override
  public String encrypt(String plaintext) {
    if (plaintext == null) {
      return null;
    }
    try {
      byte[] iv = new byte[IV_BYTES];
      random.nextBytes(iv);

      Cipher cipher = Cipher.getInstance(ALGORITHM);
      cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));

      byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

      byte[] combined = new byte[iv.length + ciphertext.length];
      System.arraycopy(iv, 0, combined, 0, iv.length);
      System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

      return Base64.getEncoder().encodeToString(combined);
    } catch (Exception e) {
      throw new IllegalStateException("AES-GCM encryption failed", e);
    }
  }

  @Override
  public String decrypt(String ciphertext) {
    if (ciphertext == null) {
      return null;
    }
    try {
      byte[] combined = Base64.getDecoder().decode(ciphertext);
      if (combined.length < IV_BYTES) {
        throw new IllegalArgumentException("Ciphertext too short");
      }
      byte[] iv = new byte[IV_BYTES];
      byte[] data = new byte[combined.length - IV_BYTES];
      System.arraycopy(combined, 0, iv, 0, IV_BYTES);
      System.arraycopy(combined, IV_BYTES, data, 0, data.length);

      Cipher cipher = Cipher.getInstance(ALGORITHM);
      cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));

      byte[] plaintext = cipher.doFinal(data);
      return new String(plaintext, StandardCharsets.UTF_8);
    } catch (Exception e) {
      throw new IllegalStateException("AES-GCM decryption failed", e);
    }
  }
}
