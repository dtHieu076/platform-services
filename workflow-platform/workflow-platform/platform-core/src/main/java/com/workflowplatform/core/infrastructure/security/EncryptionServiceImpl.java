package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM implementation of {@link EncryptionService}. The IV is
 * prepended to the ciphertext before Base64 encoding so a single opaque
 * string can be stored and later decrypted without a separate IV column.
 */
@Component
public class EncryptionServiceImpl implements EncryptionService {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int IV_LENGTH_BYTES = 12;

    private final SecretKeySpec keySpec;
    private final SecureRandom secureRandom = new SecureRandom();

    public EncryptionServiceImpl(@Value("${platform.security.encryption.key}") String base64Key) {
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        this.keySpec = new SecretKeySpec(keyBytes, "AES");
    }

    @Override
    public String encrypt(String plainText) {
        try {
            // Step 1: generate a fresh random IV for this encryption
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            // Step 2: initialize the cipher in encrypt mode
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

            // Step 3: encrypt and prepend the IV to the ciphertext
            byte[] cipherBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + cipherBytes.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherBytes, 0, combined, iv.length, cipherBytes.length);

            // Step 4: Base64-encode for safe storage as TEXT
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to encrypt value");
        }
    }

    @Override
    public String decrypt(String cipherText) {
        try {
            // Step 1: decode and split IV from ciphertext
            byte[] combined = Base64.getDecoder().decode(cipherText);
            byte[] iv = new byte[IV_LENGTH_BYTES];
            byte[] cipherBytes = new byte[combined.length - IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH_BYTES);
            System.arraycopy(combined, IV_LENGTH_BYTES, cipherBytes, 0, cipherBytes.length);

            // Step 2: initialize the cipher in decrypt mode
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

            // Step 3: decrypt and decode back to UTF-8 text
            return new String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to decrypt value");
        }
    }
}
