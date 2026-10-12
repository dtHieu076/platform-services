package com.workflowplatform.core.notification.integration;

public interface NotificationTokenGeneratorPort {
  String generateSecret(int byteLength);
}
