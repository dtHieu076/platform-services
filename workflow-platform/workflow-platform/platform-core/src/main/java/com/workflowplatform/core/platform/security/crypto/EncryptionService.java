package com.workflowplatform.core.platform.security.crypto;

public interface EncryptionService {
    String encrypt(String plainText);
    String decrypt(String cipherText);
}
