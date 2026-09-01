package com.workflowplatform.core.notification.application.port.out;

public interface NotificationEncryptionPort {
    String encrypt(String rawValue);
    String decrypt(String encryptedValue);
}
