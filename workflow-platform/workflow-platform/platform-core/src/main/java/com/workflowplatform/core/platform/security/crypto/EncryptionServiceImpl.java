package com.workflowplatform.core.platform.security.crypto;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class EncryptionServiceImpl implements EncryptionService {
    @Override
    public String encrypt(String plainText) {
        if (plainText == null) {
            return null;
        }
        return Base64.getEncoder().encodeToString(plainText.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String decrypt(String cipherText) {
        if (cipherText == null) {
            return null;
        }
        return new String(Base64.getDecoder().decode(cipherText), StandardCharsets.UTF_8);
    }
}
