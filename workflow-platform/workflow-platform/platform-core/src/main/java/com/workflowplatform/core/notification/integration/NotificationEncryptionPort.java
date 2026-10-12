package com.workflowplatform.core.notification.integration;

public interface NotificationEncryptionPort {
  String encrypt(String rawValue);

  String decrypt(String encryptedValue);
}
