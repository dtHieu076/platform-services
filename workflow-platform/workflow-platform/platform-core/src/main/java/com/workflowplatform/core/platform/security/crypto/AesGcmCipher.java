package com.workflowplatform.core.platform.security.crypto;

/**
 * AES-GCM encryption capability, tách biệt khỏi EncryptionService hiện tại (đang dùng Base64 —
 * không đủ an toàn cho secret thật).
 */
public interface AesGcmCipher {

  String encrypt(String plaintext);

  String decrypt(String ciphertext);
}
